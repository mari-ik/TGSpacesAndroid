const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const {execFileSync} = require('node:child_process');
const {createHash} = require('node:crypto');
const {chromium} = require('/reference/tests/node_modules/@playwright/test');
const PLAYWRIGHT_VERSION = require('/reference/tests/node_modules/@playwright/test/package.json').version;
assert.equal(PLAYWRIGHT_VERSION, '1.57.0');

const ORIGIN = 'http://127.0.0.1:51821';
const WEB = '/reference/web';
const EPOCH = '2026-11-26T07:00:00.000Z';
const TIMEZONE = 'Asia/Yekaterinburg';
const contentTypes = {
  '.html': 'text/html', '.js': 'application/javascript', '.json': 'application/json',
  '.css': 'text/css', '.svg': 'image/svg+xml', '.webp': 'image/webp',
  '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.png': 'image/png',
  '.woff2': 'font/woff2', '.txt': 'text/plain',
};
const bootHook = `globalThis.__fixtureReady = boot().then(async () => {
  if (!state || app.querySelector('.error-screen')) throw new Error(app.textContent);
  const {STANDARD_GIFTS} = await import(new URL('./gift-display.js' + new URL(import.meta.url).search, import.meta.url));
  return structuredClone({
    language: i18nLanguage,
    state,
    presentation: {
      identities: roles(),
      contacts: state.contacts.map(contact => ({id: contact.id, profile: lookupPerson(contact.id)}))
    },
    catalogs: {extensions: toolsUI.catalog(), standardGifts: STANDARD_GIFTS, publicationFormats, shortFormats},
    shortKits,
    visibleLivePostIds: shortPosts().map(post => post.id),
    initialDashboard: dashboardPreferences(),
    initialUi: ui
  });
});`;

function digest(data) {
  return createHash('sha256').update(data).digest('hex');
}

async function exportLanguage(browser, initialState, language) {
  const context = await browser.newContext({
    viewport: {width: 412, height: 915},
    locale: language === 'ru' ? 'ru-RU' : 'en-US',
    timezoneId: TIMEZONE,
    serviceWorkers: 'block',
  });
  const errors = [];
  const counters = {session: 0, patchedApp: 0, otherApi: 0, externalScripts: 0};
  try {
    await context.addInitScript(epoch => {
      const NativeDate = Date;
      class FixtureDate extends NativeDate {
        constructor(...args) {
          super(...(args.length ? args : [epoch]));
        }
        static now() {
          return epoch;
        }
      }
      globalThis.Date = FixtureDate;
    }, Date.parse(EPOCH));
    await context.route('**/*', async route => {
      const request = route.request();
      const url = new URL(request.url());
      if (url.origin !== ORIGIN) {
        if (url.origin === 'https://telegram.org' && url.pathname === '/js/telegram-web-app.js') {
          counters.externalScripts++;
          await route.fulfill({status: 200, contentType: 'application/javascript', body: ''});
        } else {
          errors.push('Unexpected external request: ' + url.origin);
          await route.abort();
        }
        return;
      }
      if (url.pathname === '/api/session') {
        counters.session++;
        assert.equal(request.method(), 'POST');
        assert.equal(request.postDataJSON().initData, '');
        await route.fulfill({status: 200, contentType: 'application/json', body: JSON.stringify({
          state: initialState, version: 0, ephemeral: true, mode: 'demo',
        })});
        return;
      }
      if (url.pathname.startsWith('/api/')) {
        counters.otherApi++;
        errors.push('Unexpected API request');
        await route.abort();
        return;
      }
      assert.equal(request.method(), 'GET');
      const requested = url.pathname === '/' ? '/index.html' : decodeURIComponent(url.pathname);
      const resource = await fs.realpath(path.resolve(WEB, '.' + requested));
      assert(resource.startsWith(WEB + '/'), 'Resource escaped the web directory');
      let body = await fs.readFile(resource);
      if (url.pathname === '/app.js') {
        const source = body.toString('utf8');
        assert(/\bboot\(\);\s*$/.test(source), 'The pinned app boot marker changed');
        body = Buffer.from(source.replace(/\bboot\(\);\s*$/, bootHook));
        counters.patchedApp++;
      }
      await route.fulfill({status: 200, contentType: contentTypes[path.extname(resource)] || 'application/octet-stream', body});
    });
    const page = await context.newPage();
    page.on('pageerror', error => errors.push(error.message));
    page.setDefaultTimeout(20000);
    await page.goto(ORIGIN + '/?lang=' + language, {waitUntil: 'domcontentloaded'});
    await page.waitForFunction(() => globalThis.__fixtureReady !== undefined);
    const snapshot = await page.evaluate(() => globalThis.__fixtureReady);
    assert.deepEqual(errors, []);
    assert.equal(counters.session, 1);
    assert.equal(counters.patchedApp, 1);
    assert.equal(counters.otherApi, 0);
    assert.equal(snapshot.language, language);
    assert.deepEqual(snapshot.presentation.identities.map(identity => identity.id), ['personal', 'astra', 'creator']);
    assert.deepEqual(snapshot.state.spaces.filter(space => !space.demoHidden).map(space => space.id).sort(),
      ['astra-team', 'creator-studio', 'design', 'personal']);
    assert.equal(snapshot.state.settings.gifts.items.length, 28);
    assert.equal(snapshot.visibleLivePostIds.length, 10);
    return {snapshot, counters};
  } finally {
    await context.close();
  }
}

async function main() {
  for (const variable of ['REFERENCE_COMMIT', 'REFERENCE_IMAGE', 'REFERENCE_IMAGE_ID']) {
    assert(process.env[variable], 'Use export-web-reference.py to provide source and tool provenance');
  }
  const initialState = JSON.parse(execFileSync('python3', ['-B', '-c',
    'import json, server; print(json.dumps(server.initial_state(), ensure_ascii=False))'], {
    cwd: '/reference',
    maxBuffer: 8 * 1024 * 1024,
    env: {...process.env, PYTHONDONTWRITEBYTECODE: '1', DATA_DIR: '/tmp/unused-fixture-data',
      BOT_TOKEN_FILE: '/nonexistent', BOT_POLLING: '0'},
  }));
  const browser = await chromium.launch({args: ['--disable-dev-shm-usage']});
  const captures = {};
  try {
    for (const language of ['ru', 'en']) {
      captures[language] = await exportLanguage(browser, initialState, language);
    }
  } finally {
    await browser.close();
  }
  assert.deepEqual(captures.ru.snapshot.visibleLivePostIds, captures.en.snapshot.visibleLivePostIds);
  assert.deepEqual(captures.ru.snapshot.state.settings.gifts.items.map(gift => gift.id),
    captures.en.snapshot.state.settings.gifts.items.map(gift => gift.id));
  const manifest = {
    schemaVersion: 1,
    sourceCommit: process.env.REFERENCE_COMMIT,
    dockerImage: process.env.REFERENCE_IMAGE,
    dockerImageId: process.env.REFERENCE_IMAGE_ID,
    playwrightVersion: PLAYWRIGHT_VERSION,
    clock: EPOCH,
    timezone: TIMEZONE,
    virtualOrigin: ORIGIN,
    mode: 'offline-routed-browser',
    files: {},
  };
  for (const language of ['ru', 'en']) {
    const filename = 'raw-' + language + '.json';
    const body = JSON.stringify(captures[language].snapshot, null, 2) + '\n';
    const temporary = '/output/.' + filename + '.tmp';
    await fs.writeFile(temporary, body, {mode: 0o600});
    await fs.rename(temporary, '/output/' + filename);
    manifest.files[language] = {file: filename, bytes: Buffer.byteLength(body), sha256: digest(body),
      checks: captures[language].counters};
  }
  const manifestTemporary = '/output/.manifest.json.tmp';
  await fs.writeFile(manifestTemporary, JSON.stringify(manifest, null, 2) + '\n', {mode: 0o600});
  await fs.rename(manifestTemporary, '/output/manifest.json');
  console.log(JSON.stringify({sourceCommit: manifest.sourceCommit, files: manifest.files}));
}

main().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});
