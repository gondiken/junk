// Renders icon.html into android/res. Needs Node with Playwright: node art/render.js
const { chromium } = require('playwright');
const path = require('path');
(async () => {
  const res = path.join(__dirname, '../android/res');
  const browser = await chromium.launch();
  const page = await browser.newPage();
  await page.goto('file://' + path.join(__dirname, 'icon.html'));
  const shot = async (part, size, file, inset = 0) => {
    await page.evaluate(([p, i]) => {
      document.body.dataset.part = p;
      const s = document.querySelector('svg');
      s.setAttribute('viewBox', `${i} ${i} ${108 - 2 * i} ${108 - 2 * i}`);
      s.style.borderRadius = i ? '22%' : 0;
    }, [part, inset]);
    await page.setViewportSize({ width: size, height: size });
    await page.screenshot({ path: file, omitBackground: true });
  };
  await shot('back', 432, res + '/drawable-xxxhdpi/icon_back.png');
  await shot('front', 432, res + '/drawable-xxxhdpi/icon_front.png');
  await shot('both', 192, res + '/mipmap-xxxhdpi/icon.png', 17);
  if (process.argv[2]) await shot('both', 1024, process.argv[2], 17);
  await browser.close();
})();
