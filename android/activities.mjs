import {readFile, writeFile} from 'node:fs/promises'
import {resolve} from 'node:path'
import {createRequire} from 'node:module'

const examples = resolve('../.agents/skills/marble-builder/examples')
const {build} = createRequire(examples + '/package.json')('esbuild')
const viewport = await readFile('checkpoints/viewport.js','utf8')
const common = await readFile('checkpoints/storage.js', 'utf8')
for (const name of ['bee-builder','hidden-cubes','moon-visit','otter-forest','sky-colour-explorer']) {
    const dir = resolve(examples, name)
    const shell = await readFile(dir + '/experience.html', 'utf8')
    const source = await readFile(dir + '/source/app.js', 'utf8')
    const adapter = await readFile('checkpoints/' + name + '.js', 'utf8')
    const extra = '\n' + common + '\n' + adapter
    const contents = name === 'bee-builder'
        ? source.replace(/\}\)\(\);\s*$/, () => extra + '\n})();')
        : source + extra
    const bundle = await build({
        stdin: {contents: viewport + "\n" + contents, resolveDir: dir + '/source'}, bundle:true, minify:true,
        format:'iife', target:'es2020', write:false, legalComments:'inline'
    })
    const script = bundle.outputFiles[0].text.replace(/<\/script/gi, '<\\/script')
    const start = shell.lastIndexOf('<script>')
    if (start < 0 || !contents.includes('saveCheckpoint')) throw Error(name)
    const html = shell.slice(0,start) + '<script>' + script + shell.slice(shell.lastIndexOf('</script>'))
    await writeFile('build/catalogue/' + name + '.html',html)
}
