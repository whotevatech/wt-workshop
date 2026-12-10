// Approved final artwork takes precedence over legacy procedural generators.
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
function apply() {
 const project = path.join(__dirname, '..');
 const source = path.join(project, 'art-source/approved-workshop');
 const manifest = JSON.parse(fs.readFileSync(path.join(source, 'SHA256SUMS.json'), 'utf8'));
 // Validate everything before writing any outputs.
 for (const [relative, expected] of Object.entries(manifest)) {
  if (!relative.startsWith('assets/') || relative.split('/').includes('..')) throw Error('Invalid approved artwork path: '+relative);
  const actual=crypto.createHash('sha256').update(fs.readFileSync(path.join(source, relative))).digest('hex');
  if(actual!==expected) throw Error('Approved artwork checksum mismatch: '+relative);
 }
 for(const relative of Object.keys(manifest)) {
  const prefix=relative.startsWith('assets/wt_beeblock_workshop/')?'beeblock-addon/src/main/resources':'src/main/resources';
  const target=path.join(project,prefix,relative);fs.mkdirSync(path.dirname(target),{recursive:true});fs.copyFileSync(path.join(source,relative),target);
 }
 const u=require('./texture-utils.cjs'), counts={};
 for(const tool of ['pickaxe','axe','shovel','hoe','sword','hammer','excavator','broad_axe']) counts[tool]=['haste','luck','diamond','sharpness','reinforced','fiery','siphoning'].map(style=>{
  const png=u.decodePng(fs.readFileSync(path.join(project,'src/main/resources/assets/wt_workshop/textures/item',tool+'_'+style+'.png')));let count=0;for(let i=3;i<png.pixels.length;i+=4)if(png.pixels[i])count++;return count;
 });
 fs.writeFileSync(path.join(project,'art-source/modifier-overlay-counts.json'),JSON.stringify(counts,null,2)+'\n');
 console.log('Restored '+Object.keys(manifest).length+' approved Workshop artwork files.');
}
module.exports={apply};
if(require.main===module) apply();
