// Run with the bundled Node runtime. Requires Playwright from the workspace dependency bundle.
const path = require('path');
const { pathToFileURL } = require('url');
const { chromium } = require(process.env.PLAYWRIGHT_MODULE || 'C:/Users/sutil/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright');
(async () => {
 const browser=await chromium.launch({executablePath:process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe',headless:true});
 const page=await browser.newPage({viewport:{width:1600,height:1300},deviceScaleFactor:1});
 await page.goto(pathToFileURL(path.join(__dirname,'index.html')).href);
 await page.evaluate(()=>document.fonts.ready);
 await page.screenshot({path:path.join(__dirname,'comparativo-cartas.png'),fullPage:true});
 await page.setViewportSize({width:390,height:850});
 await page.screenshot({path:path.join(__dirname,'comparativo-mobile.png'),fullPage:true});
 console.log(JSON.stringify({cards:await page.locator('.card').count(),fontLoaded:await page.evaluate(()=>document.fonts.check('16px Alegreya')),pageWidth:await page.evaluate(()=>document.documentElement.scrollWidth)},null,2));
 await browser.close();
})().catch(e=>{console.error(e);process.exit(1)});
