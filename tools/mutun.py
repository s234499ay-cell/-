import re, html, json, subprocess

def page(name):
    raw = subprocess.check_output(['curl', '-fsSL', '-A', 'Mozilla/5.0',
        f'https://surahquran.com/Tajweed/{name}.html']).decode('utf-8')
    raw = re.sub(r'(?is)<(script|style|head)\b.*?</\1>', '', raw)
    raw = re.sub(r'(?i)<(br|/p|/div|/li|/h\d|/tr|/td)\b[^>]*>', '\n', raw)
    return html.unescape(re.sub(r'<[^>]+>', '', raw))

def bare(s):
    return re.sub('[\u064B-\u0652\u0670\u0640\u200c\u200f]', '', s)

def verses(text, total, marker, split):
    found, pos = [], 0
    for n in range(1, total + 1):
        m = re.compile(marker % n).search(text, pos)
        assert m, f'لم أجد البيت {n}'
        found.append(m); pos = m.end()
    out = []
    for i, m in enumerate(found):
        seg = text[m.end(): found[i + 1].start() if i + 1 < total else m.end() + 300]
        a, b = split(seg)
        for h in (a, b):
            assert 6 < len(bare(h)) < 60, f'البيت {i + 1} غير سليم: {h!r}'
        out.append([a, b])
    return out

def two_lines(seg):
    p = [x.strip() for x in re.split(r'\n|\t|\s{3,}|\xa0{2,}', seg) if x.strip()]
    return p[0], p[1]

def dots(seg):
    a, rest = re.split(r'…|\.\.\.', seg, maxsplit=1)
    b = re.split(r'\n|\d+\s*-|\[|\* *\*|Read', rest.strip())[0]
    return a.strip(' *\n'), b.strip(' *\n\u200c')

t = page('tohfat-alatfal')
j = page('aljazariah')
j = j[j.index('بسم الله الرحمن الرحيم'):]
data = {
 'tuhfa': {'title': 'تحفة الأطفال', 'author': 'سليمان الجمزوري',
   'chapters': [[1,'المقدمة'],[6,'النون الساكنة والتنوين'],[17,'النون والميم المشددتان'],[18,'الميم الساكنة'],[24,'لام أل ولام الفعل'],[30,'المثلان والمتقاربان والمتجانسان'],[35,'أقسام المد'],[42,'أحكام المد'],[48,'أقسام المد اللازم'],[58,'الخاتمة']],
   'verses': verses(t, 61, r'\(\s*%d\s*\)', two_lines)},
 'jazari': {'title': 'المقدمة الجزرية', 'author': 'ابن الجزري',
   'chapters': [[1,'المقدمة'],[9,'مخارج الحروف'],[20,'صفات الحروف'],[27,'التجويد'],[34,'الترقيق'],[41,'الراءات'],[44,'اللامات'],[45,'أحكام متفرقة'],[52,'الضاد والظاء'],[60,'التحذيرات'],[62,'النون والميم المشددتان والميم الساكنة'],[65,'النون الساكنة والتنوين'],[69,'المد'],[73,'الوقف والابتداء'],[79,'المقطوع والموصول'],[94,'التاءات'],[101,'همز الوصل'],[104,'الوقف على أواخر الكلم'],[106,'الخاتمة']],
   'verses': verses(j, 109, r'(?<!\d)%d(?!\d)(?!\s*-)', dots)},
}
json.dump(data, open('app/src/main/assets/mutun.json', 'w', encoding='utf-8'), ensure_ascii=False)
for k, v in data.items():
    print(v['title'], len(v['verses']), '|', v['verses'][0], '|', v['verses'][-1])
