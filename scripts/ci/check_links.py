"""Relative Markdown link and heading-anchor check.

Scans *.md in the repository root, docs/ and .github/. Every relative link must point to an
existing file or directory, and every #anchor into a Markdown file must match a heading slug
(GitHub rules) or an explicit <a name/id>. Exits 1 and lists each broken link.

Usage: python scripts/ci/check_links.py [repo_root]
"""
import os
import re
import sys

SCAN_DIRS = ('docs', '.github')
FENCE = re.compile(r'```.*?```', re.S)
CODE_SPAN = re.compile(r'`[^`\n]*`')
LINK = re.compile(r'\]\(([^)\s]+)\)')
HEADING = re.compile(r'^#{1,6}\s+(.+?)\s*#*\s*$', re.M)


def heading_slugs(text):
    seen, slugs = {}, set()
    for h in HEADING.findall(FENCE.sub('', text)):
        h = re.sub(r'\[([^\]]*)\]\([^)]*\)', r'\1', h)
        s = re.sub(r'[^\w\- ]', '', h.lower().replace('`', '')).replace(' ', '-')
        n = seen.get(s, 0)
        seen[s] = n + 1
        slugs.add(s if n == 0 else f'{s}-{n}')
    slugs |= set(re.findall(r'<a (?:name|id)="([^"]+)"', text))
    return slugs


def markdown_files(root):
    files = [os.path.join(root, f) for f in sorted(os.listdir(root)) if f.endswith('.md')]
    for d in SCAN_DIRS:
        for base, _, names in os.walk(os.path.join(root, d)):
            files += [os.path.join(base, f) for f in sorted(names) if f.endswith('.md')]
    return files


def check(root):
    cache, broken, count = {}, [], 0
    files = markdown_files(root)
    for f in files:
        text = CODE_SPAN.sub('', FENCE.sub('', open(f, encoding='utf-8').read()))
        rel = os.path.relpath(f, root).replace(os.sep, '/')
        for target in LINK.findall(text):
            if re.match(r'^(https?:|mailto:)', target):
                continue
            count += 1
            path, _, anchor = target.partition('#')
            dest = os.path.normpath(os.path.join(os.path.dirname(f), path)) if path else f
            if not os.path.exists(dest):
                broken.append(f'{rel}: missing file -> {target}')
            elif anchor and dest.endswith('.md'):
                if dest not in cache:
                    cache[dest] = heading_slugs(open(dest, encoding='utf-8').read())
                if anchor.lower() not in cache[dest]:
                    broken.append(f'{rel}: missing anchor -> {target}')
    return len(files), count, broken


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    nfiles, nlinks, broken = check(root)
    for b in broken:
        print(f'BROKEN  {b}')
    print(f'files: {nfiles} · relative links: {nlinks} · broken: {len(broken)}')
    return 1 if broken else 0


if __name__ == '__main__':
    sys.exit(main())
