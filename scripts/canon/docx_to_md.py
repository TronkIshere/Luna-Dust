"""Convert the owner's Lore Bible .docx to Markdown, and check the import.

usage:
  python scripts/canon/docx_to_md.py <in.docx> <out.md>      convert
  python scripts/canon/docx_to_md.py --check <in.docx> <md>  compare text section by section

Stdlib only (no pandoc). Handles Heading1-3, list paragraphs (by indent level),
Code paragraphs, bold/italic runs and tables (cell paragraphs joined with <br>).
The check strips Markdown markup from both sides and compares the text of every
section (split at headings), so a lost or changed paragraph, row or cell fails.
"""
import re, sys, zipfile
sys.stdout.reconfigure(encoding="utf-8")
import xml.etree.ElementTree as ET

W = '{http://schemas.openxmlformats.org/wordprocessingml/2006/main}'


def _runs(p):
    out = []
    for r in p.iter(W + 'r'):
        t = ''.join((x.text or '') if x.tag == W + 't' else ('\t' if x.tag == W + 'tab' else ('\n' if x.tag == W + 'br' else ''))
                    for x in r)
        if not t:
            continue
        rp = r.find(W + 'rPr')
        b = rp is not None and rp.find(W + 'b') is not None and rp.find(W + 'b').get(W + 'val') not in ('0', 'false')
        i = rp is not None and rp.find(W + 'i') is not None and rp.find(W + 'i').get(W + 'val') not in ('0', 'false')
        out.append((t, b, i))
    return out


def _inline(runs):
    s = ''
    for t, b, i in runs:
        lead, core, trail = re.match(r'^(\s*)(.*?)(\s*)$', t, re.S).groups()
        if core and (b or i):
            mark = '**' if b else ''
            mark += '*' if i else ''
            core = mark + core + mark[::-1]
        s += lead + core + trail
    return s.replace('**  **', ' ').replace('****', '')


def _style(p):
    ps = p.find(W + 'pPr')
    st = ps.find(W + 'pStyle') if ps is not None else None
    lvl = ps.find(W + 'numPr/' + W + 'ilvl') if ps is not None else None
    return (st.get(W + 'val') if st is not None else ''), int(lvl.get(W + 'val')) if lvl is not None else 0


def _cell(tc):
    return '<br>'.join(_inline(_runs(p)).strip().replace('|', '\\|').replace('\n', '<br>')
                       for p in tc.findall(W + 'p') if _inline(_runs(p)).strip())


def convert(path):
    body = ET.fromstring(zipfile.ZipFile(path).read('word/document.xml')).find(W + 'body')
    lines, code = [], False
    for el in body:
        if el.tag == W + 'p':
            st, lvl = _style(el)
            text = _inline(_runs(el)).rstrip()
            if st == 'Code':
                if not code:
                    lines += ['```']
                    code = True
                lines += [''.join(t for t, _, _ in _runs(el))]
                continue
            if code:
                lines += ['```', '']
                code = False
            if not text.strip():
                continue
            if st.startswith('Heading'):
                lines += ['#' * int(st[7:] or 1) + ' ' + re.sub(r'\*+', '', text).strip(), '']
            elif st == 'ListParagraph' or el.find(W + 'pPr/' + W + 'numPr') is not None:
                lines += ['  ' * lvl + '- ' + text.strip()]
            else:
                lines += [text, '']
        elif el.tag == W + 'tbl':
            if code:
                lines += ['```', '']
                code = False
            if lines and lines[-1].startswith('- '):
                lines += ['']
            rows = [[_cell(tc) for tc in tr.findall(W + 'tc')] for tr in el.findall(W + 'tr')]
            n = max(len(r) for r in rows)
            rows = [r + [''] * (n - len(r)) for r in rows]
            lines += ['| ' + ' | '.join(rows[0]) + ' |', '|' + '---|' * n]
            lines += ['| ' + ' | '.join(r) + ' |' for r in rows[1:]] + ['']
    if code:
        lines += ['```']
    # blank line after each list block
    out = []
    for i, l in enumerate(lines):
        out.append(l)
        nxt = lines[i + 1] if i + 1 < len(lines) else ''
        if l.lstrip().startswith('- ') and nxt and not nxt.lstrip().startswith('- '):
            out.append('')
    return '\n'.join(out).rstrip() + '\n'


def _norm(s):
    s = s.replace('<br>', ' ').replace('\\|', '|')
    s = re.sub(r'[*`]', '', s)
    s = re.sub(r'[|#>-]', ' ', s)
    return re.sub(r'\s+', ' ', s).strip()


def _sections(md):
    secs, cur = [], ['(start)', []]
    for l in md.splitlines():
        if re.match(r'^#{1,3} ', l):
            secs.append(cur)
            cur = [l.lstrip('# ').strip(), []]
        else:
            cur[1].append(l)
    secs.append(cur)
    return [(h, _norm('\n'.join(b))) for h, b in secs]


def _raw_sections(path):
    """Sections straight from the XML text nodes, independent of convert()."""
    body = ET.fromstring(zipfile.ZipFile(path).read('word/document.xml')).find(W + 'body')
    secs, cur = [], ['(start)', []]
    for p in body.iter(W + 'p'):
        t = ''.join(x.text or '' for x in p.iter(W + 't'))
        if _style(p)[0].startswith('Heading') and t.strip():
            secs.append(cur)
            cur = [re.sub(r'\s+', ' ', t).strip(), []]
        else:
            cur[1].append(t)
    secs.append(cur)
    return [(h, _norm(' '.join(b))) for h, b in secs]


def check(docx, md_path):
    src = [(_norm(h), t) for h, t in _raw_sections(docx)]
    md = open(md_path, encoding='utf-8').read()
    start = md.find('\n# ')  # the import header above the first H1 is ours, not the owner's
    got = [(_norm(h), t) for h, t in _sections(md[start + 1:] if start >= 0 else md)]
    got = [g for g in got if g[0] != '(start)' or g[1]]
    src = [g for g in src if g[0] != '(start)' or g[1]]
    bad = 0
    for i, (h, t) in enumerate(src):
        g = got[i] if i < len(got) else ('<missing>', '')
        ok = g[0] == h and g[1] == t
        bad += not ok
        print(('OK  ' if ok else 'DIFF') + f' {i + 1:02d} {h[:70]}  ({len(t)} chars)')
    if len(got) != len(src):
        bad += 1
        print(f'DIFF section count: docx {len(src)} vs md {len(got)}')
    print(f'{len(src)} sections, {bad} differences')
    return bad


if __name__ == '__main__':
    if sys.argv[1] == '--check':
        sys.exit(1 if check(sys.argv[2], sys.argv[3]) else 0)
    open(sys.argv[2], 'w', encoding='utf-8', newline='\n').write(convert(sys.argv[1]))
