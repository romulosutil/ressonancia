// Gallery of actual Compose captures; no browser implementation of card mechanics.
const path = require('path');
const { pathToFileURL } = require('url');
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'C:/Users/sutil/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright');
(async () => {
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless:true});
  try {
    const page = await browser.newPage({viewport:{width:1600,height:1300},deviceScaleFactor:1});
    await page.goto(pathToFileURL(path.join(__dirname,'index.html')).href);
    await page.evaluate(async () => { await document.fonts.ready; await Promise.all([...document.images].map(i=>i.decode())); });
    await page.screenshot({path:path.join(__dirname,'comparativo-cartas.png'),fullPage:true});
    await page.locator('.concept').screenshot({path:path.join(__dirname,'conceito-detroit-smash.png')});
    await page.locator('.concept-card').screenshot({path:path.join(__dirname,'carta-detroit-smash.png')});
    console.log(JSON.stringify({images:await page.locator('img').count(),width:await page.evaluate(()=>document.documentElement.scrollWidth)}));
    await page.setViewportSize({width:390,height:850});
    if (await page.evaluate(()=>document.documentElement.scrollWidth > innerWidth)) throw new Error('Mobile gallery overflows');
    await page.screenshot({path:path.join(__dirname,'comparativo-mobile.png'),fullPage:true});
  } finally { await browser.close(); }
})().catch(e=>{console.error(e);process.exit(1)});
