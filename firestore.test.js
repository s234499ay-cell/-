const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const OWNER_UID = "owner_uid_1";
const OWNER_EMAIL = "s234499at@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("dhikr_categories").get());
  await assertFails(unauthDb.collection("prayer_rulings").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      role: "user",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated user can manage own profile with role='user' only and cannot escalate role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "user",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      city: "Makkah",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "owner",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update)
  await assertFails(
    aliceDb.collection("users").doc("alice_ghost").set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "user",
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user PII isolation on users and dhikr_progress", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      role: "user",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("dhikr_progress").doc("d1").set({
      userId: BOB_UID,
      dhikrId: "d1",
      currentCount: 10,
      completedCount: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("dhikr_progress").get());

  // Alice can write her own progress (no @DocumentId 'id' field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_progress").doc("d1").set({
      userId: ALICE_UID,
      dhikrId: "d1",
      currentCount: 33,
      completedCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dhikr_progress").get()
  );
});

test("Regular user and unverified email spoof cannot modify Owner collections", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(
    aliceDb.collection("dhikr_categories").doc("cat_1").set({
      titleAr: "أذكار الصباح",
      iconKey: "sun",
      sortOrder: 1,
      visible: true,
      updatedBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Spoofed email without email_verified == true must fail
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("dhikr_categories").doc("cat_1").set({
      titleAr: "أذكار الصباح",
      iconKey: "sun",
      sortOrder: 1,
      visible: true,
      updatedBy: "spoof_uid",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Verified Owner can manage all content collections and authenticated users can read them", async () => {
  const past = new Date(Date.now() - 5000);
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  // Category create + update
  await assertSucceeds(
    ownerDb.collection("dhikr_categories").doc("morning").set({
      titleAr: "أذكار الصباح والمساء",
      titleEn: "Morning & Evening",
      iconKey: "sun",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("dhikr_categories").doc("morning").update({
      titleAr: "أذكار الصباح",
      updatedBy: OWNER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subcategory + DhikrItem
  await assertSucceeds(
    ownerDb.collection("dhikr_subcategories").doc("sub_1").set({
      categoryId: "morning",
      titleAr: "أذكار الاستيقاظ",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("dhikr_items").doc("dhikr_1").set({
      categoryId: "morning",
      subcategoryId: "sub_1",
      arabicText: "سبحان الله وبحمده",
      hasCounter: true,
      targetCount: 100,
      sortOrder: 1,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // PrayerRuling
  await assertSucceeds(
    ownerDb.collection("prayer_rulings").doc("ruling_1").set({
      category: "conditions",
      titleAr: "استقبال القبلة",
      bodyAr: "استقبال القبلة شرط لصحة الصلاة مع القدرة.",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // AppConfig + FeaturedItem + QuranCatalogItem + Translation
  await assertSucceeds(
    ownerDb.collection("app_configs").doc("about").set({
      configType: "about",
      titleAr: "يقين | Yaqeen",
      bodyAr: "تطبيق إسلامي شامل",
      version: "1.0.0",
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("featured_items").doc("feat_1").set({
      titleAr: "ورد اليوم",
      targetSection: "adhkar",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("quran_items").doc("q_1").set({
      titleAr: "مصحف المدينة المنورة",
      descriptionAr: "عرض السور والآيات برواية حفص",
      surahNumber: 1,
      ayahCount: 7,
      revelationType: "meccan",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    ownerDb.collection("translations").doc("t_1").set({
      translationKey: "home_welcome",
      ar: "مرحباً بكم في يقين",
      en: "Welcome to Yaqeen",
      idLang: "Selamat datang di Yaqeen",
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    ownerDb.collection("featured_items").doc("feat_future").set({
      titleAr: "Future",
      targetSection: "home",
      sortOrder: 2,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Authenticated regular user can read all public content collections
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("dhikr_categories").get());
  await assertSucceeds(aliceDb.collection("dhikr_subcategories").get());
  await assertSucceeds(aliceDb.collection("dhikr_items").get());
  await assertSucceeds(aliceDb.collection("prayer_rulings").get());
  await assertSucceeds(aliceDb.collection("app_configs").doc("about").get());
  await assertSucceeds(aliceDb.collection("featured_items").get());
  await assertSucceeds(aliceDb.collection("quran_items").get());
  await assertSucceeds(aliceDb.collection("translations").get());
});

test("Server-backed admins/{uid} role verification and media_items HTTPS validation", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Regular user cannot self-promote to admins/{uid} or write media_items
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "owner",
      status: "active",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("media_items").doc("m_1").set({
      titleAr: "صورة",
      imageUrl: "https://example.com/banner.jpg",
      sectionKey: "home",
      sortOrder: 1,
      visible: true,
      updatedBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Verified owner (case-insensitive S234499at@gmail.com) can bootstrap admins/{uid}
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "S234499at@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    ownerDb.collection("admins").doc(OWNER_UID).set({
      userId: OWNER_UID,
      role: "owner",
      status: "active",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(ownerDb.collection("admins").doc(OWNER_UID).get());

  // Owner can add valid HTTPS or asset:// media items, but insecure schemes fail
  await assertFails(
    ownerDb.collection("media_items").doc("m_bad").set({
      titleAr: "غير آمن",
      imageUrl: "http://example.com/insecure.jpg",
      sectionKey: "home",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    ownerDb.collection("media_items").doc("m_ok").set({
      titleAr: "شعار يقين",
      imageUrl: "asset://img_home_banner",
      sectionKey: "home",
      sortOrder: 1,
      visible: true,
      updatedBy: OWNER_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("media_items").get());
});

