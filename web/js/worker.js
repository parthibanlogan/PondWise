// Runs the Java engine off the main thread so the page stays responsive.
// 1. Normal use (GitHub Pages, phone, offline): java/app.js, the Java core compiled by TeaVM.
// 2. Development without TeaVM: the JVM development server (tools/DevServer.java) answers /api/*.
let java = null;
let bridge = false;

async function text(url) {
  const r = await fetch(url);
  if (!r.ok) throw new Error(url + ': HTTP ' + r.status);
  return r.text();
}

async function api(fn, args) {
  const r = await fetch('../api/' + fn, {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(args)
  });
  if (!r.ok) throw new Error('development server: HTTP ' + r.status);
  return r.text();
}

async function load() {
  try {
    java = await import('../java/app.js');
  } catch (e) {
    bridge = true;
  }
  if (bridge) {
    return { kind: 'Java 21 on the development server (JVM bridge)', result: await api('init', []) };
  }
  const [terrain, era5] = await Promise.all([
    text('../data/vellore_hills_grid.json'), text('../data/era5_precip_grid.json')]);
  return { kind: 'Java compiled to JavaScript by TeaVM, running in this browser', result: java.init(terrain, era5) };
}

let ready = null;   // every call waits until the engine has loaded

onmessage = async (event) => {
  const { id, fn, args } = event.data;
  try {
    if (!ready) ready = load();
    const loaded = await ready;
    let out;
    if (fn === 'load') out = loaded;
    else if (bridge) out = await api(fn, args);
    else out = java[fn](...args);
    postMessage({ id, ok: true, out });
  } catch (e) {
    postMessage({ id, ok: false, error: String((e && e.message) || e) });
  }
};
