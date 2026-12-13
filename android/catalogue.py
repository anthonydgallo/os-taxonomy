"""Build the offline Skill Atlas assets from the checked-in Marble snapshot."""
import hashlib
import json
from pathlib import Path
import sqlite3
import subprocess

root = Path('..')
data = root / 'data'
out = Path('build/catalogue')
out.mkdir(parents=True, exist_ok=True)
manifest = json.loads((data / 'manifest.json').read_text())
for name, info in manifest['files'].items():
    if hashlib.sha256((data / name).read_bytes()).hexdigest() != info['sha256']:
        raise ValueError(f'Unexpected checksum for {name}')


def rows(name, key):
    return json.loads((data / (name + '.json')).read_text())[key]


dbfile = out / 'atlas.db'
if dbfile.exists():
    dbfile.unlink()
db = sqlite3.connect(dbfile)
db.executescript("""
CREATE TABLE topic(id TEXT PRIMARY KEY, title, subject, domain, low INTEGER, high INTEGER,
                   description, evidence, prompt, guidance, summary);
CREATE TABLE edge(topic, prerequisite, strength, reason);
CREATE INDEX needs ON edge(topic);
CREATE INDEX unlocks ON edge(prerequisite);
CREATE TABLE standard(topic, code, context, source, url);
CREATE INDEX by_topic ON standard(topic);
CREATE INDEX by_code ON standard(code COLLATE NOCASE);
CREATE INDEX by_name ON topic(title COLLATE NOCASE);
CREATE VIRTUAL TABLE search USING fts4(title, description, codes, tokenize=unicode61);
""")
guides = {r['topicId']: r['learn']['summary'] for r in rows('teaching-research', 'records')}
clusters = {(r['subject'], r['domain'], r['ageRangeStart']): r['summary']
            for r in rows('clusters', 'clusters')}
for t in rows('topics', 'topics'):
    summary = clusters.get((t['subject'], t['domain'], t['ageRangeStart']))
    db.execute('INSERT INTO topic VALUES(?,?,?,?,?,?,?,?,?,?,?)',
               (t['id'], t['name'], t['subject'], t['domain'], t['ageRangeStart'],
                t['ageRangeEnd'], t['description'], '\n\n'.join('• ' + e for e in t['evidence']),
                (t.get('assessmentPrompt') or '').replace('{{name}}', 'the learner'),
                guides.get(t['id']), summary))
for e in rows('dependencies', 'dependencies'):
    db.execute('INSERT INTO edge VALUES(?,?,?,?)',
               (e['topicId'], e['prerequisiteId'], e['strength'], e.get('reason','')))
sources = {s['key']: (s['code'], c['name'], s.get('sourceUrl') or s.get('data',{}).get('sourceUrl') or c['sourceUrl'])
           for c in rows('curriculum-standards', 'curricula') for s in c['topics']}
public_pages = {
    'us_common_core_state_standards_english.pdf': 'https://www.thecorestandards.org/ELA-Literacy/',
    'us_common_core_state_standards_maths.pdf': 'https://www.thecorestandards.org/Math/',
    'england_national_curriculum_ks1_and_ks2.pdf':
        'https://www.gov.uk/government/publications/national-curriculum-in-england-primary-curriculum',
}
for a in rows('curriculum-alignments', 'alignments'):
    context = ' · '.join(str(a[k]) for k in ('scope','country','region','framework') if a.get(k))
    context += f" · Ages {a['ageRangeStart']}–{a['ageRangeEnd']}"
    for key in a['standards']:
        code, source, url = sources[key]
        if url.startswith('gs://'):
            url = public_pages[url.split('/')[-1]]
        db.execute('INSERT INTO standard VALUES(?,?,?,?,?)', (a['topicId'],code,context,source,url))
db.execute("""INSERT INTO search(docid,title,description,codes)
              SELECT rowid,title,description,(SELECT group_concat(code,' ') FROM standard WHERE topic=id)
              FROM topic""")
for table, count in [('topic','topics'),('edge','dependencies'),('search','topics')]:
    assert db.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0] == manifest['counts'][count]
assert len(sources) == manifest['counts']['curriculumStandards']
assert db.execute('SELECT COUNT(guidance) FROM topic').fetchone()[0] == manifest['counts']['teachingResearch']
assert db.execute('SELECT COUNT(*) FROM (SELECT DISTINCT topic,code,source FROM standard)').fetchone()[0] == manifest['counts']['topicStandardLinks']
assert not db.execute("SELECT 1 FROM standard WHERE url NOT LIKE 'http%'").fetchone()
assert not db.execute('''SELECT 1 FROM edge WHERE topic NOT IN (SELECT id FROM topic)
                         OR prerequisite NOT IN (SELECT id FROM topic)''').fetchone()
assert db.execute("SELECT 1 FROM search WHERE search MATCH 'AC9E6LY03'").fetchone()
db.commit()
db.close()
notices = ['Marble Skill Taxonomy (v1) · © Generative Spark, Inc. (Marble) · https://withmarble.com',
           'Source d0e6832 · ODbL 1.0 database · CC BY-SA 4.0 content and examples',
           'Skill Atlas adapts the database to SQLite and adds activity checkpoints.',
           'https://github.com/withmarbleapp/os-taxonomy/tree/d0e6832']
for file in ['PROVENANCE.md', 'LICENSE', 'LICENSE-CONTENT']:
    notices.append((root / file).read_text())
examples = root / '.agents/skills/marble-builder/examples'
for file in sorted(examples.glob('*/*.txt')):
    notices.append(file.parent.name + '\n' + file.read_text())
(out / 'credits.txt').write_text('\n\n'.join(notices))
if not (examples / 'node_modules/esbuild').exists():
    subprocess.run(['npm','ci','--no-audit','--no-fund'], cwd=examples, check=True)
subprocess.run(['node','activities.mjs'], check=True)
for page in out.glob('*.html'):
    image = examples / page.stem / 'screenshots/entry.png'
    page.with_suffix('.png').write_bytes(image.read_bytes())
(out / 'digest').write_text(hashlib.sha256(dbfile.read_bytes()).hexdigest())
