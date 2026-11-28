const fs=require('fs');const path=require('path');const{pathToFileURL}=require('url');
const{chromium}=require(process.env.PLAYWRIGHT_MODULE||'C:/Users/sutil/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright');
const root=path.resolve(__dirname,'../../..');
const roleIcons={};
for(const [role,file] of Object.entries({attack:'ic_role_attack',defense:'ic_role_defense',support:'ic_role_inspiration'})){
 const xml=fs.readFileSync(path.join(root,`android/app/src/main/res/drawable/${file}.xml`),'utf8');
 const iconPath=xml.match(/android:pathData="([^"]+)"/)[1];
 roleIcons[role]=`<svg viewBox="0 0 512 512"><path d="${iconPath}"/></svg>`;
}
fs.writeFileSync(path.join(__dirname,'icons.js'),`const roleIcons=${JSON.stringify(roleIcons)};\n`);
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROME_PATH||'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});
 try{
  const page=await browser.newPage({viewport:{width:1600,height:1500},deviceScaleFactor:1});
  await page.goto(pathToFileURL(path.join(__dirname,'index.html')).href);
  await page.evaluate(async()=>{await document.fonts.ready;await Promise.all([...document.images].map(i=>i.decode()));});
  const alignment=await page.locator('.card:not(.fan .card) .name').evaluateAll(nodes=>nodes.map(n=>{
   const text=n.querySelector('span'),box=n.getBoundingClientRect(),rect=text.getBoundingClientRect();
   return {name:text.textContent,centerError:Math.abs((box.left+box.width/2)-(rect.left+rect.width/2)),fits:text.scrollWidth<=n.clientWidth,transform:getComputedStyle(text).transform};
  }));
  if(alignment.some(n=>n.centerError>1||!n.fits||n.transform!=='none'))throw new Error('Title alignment failure');
  await page.screenshot({path:path.join(__dirname,'comparativo-solvarra.png'),fullPage:true});
  await page.locator('.ranks').screenshot({path:path.join(__dirname,'ranks-solvarra.png')});
  await page.locator('.ranks').screenshot({path:path.join(__dirname,'funcoes-solvarra.png')});
  await page.locator('.hero-pair').screenshot({path:path.join(__dirname,'rhen-tecnicas.png')});
  const hero=page.locator('.hero-pair .card').last();
  await hero.evaluate(el=>el.style.setProperty('--cw','420px'));
  await hero.screenshot({path:path.join(__dirname,'rhen-impacto-alvorecer-card.png')});
  fs.copyFileSync(path.join(__dirname,'rhen-impacto-alvorecer-card.png'),path.join(__dirname,'rhen-impacto-alvorecer-funcao-v2.png'));
  await hero.evaluate(el=>el.style.removeProperty('--cw'));
  const widths=[];
  for(const width of [390,320]){
   await page.setViewportSize({width,height:850});
   const overflow=await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth);
   widths.push({width,overflow});
   await page.screenshot({path:path.join(__dirname,`comparativo-${width}px.png`),fullPage:true});
   if(overflow)throw new Error(`Mobile overflow at ${width}px`);
  }
  const result={cards:await page.locator('.card').count(),projectRoleIcons:await page.locator('.role svg').count(),visibleRankLabels:await page.locator('.rank-label').count(),roles:await page.locator('.ranks .role').evaluateAll(ns=>ns.map(n=>n.dataset.role)),alignment,widths};
  fs.writeFileSync(path.join(__dirname,'verificacao-browser.json'),JSON.stringify(result,null,2));
  console.log(JSON.stringify(result));
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exit(1)});
