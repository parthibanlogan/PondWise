// Promise-based calls into the Java engine running in js/worker.js.
const worker = new Worker(new URL('./worker.js', import.meta.url), { type: 'module' });
const pending = new Map();
let seq = 0;

worker.onmessage = (event) => {
  const { id, ok, out, error } = event.data;
  const p = pending.get(id);
  pending.delete(id);
  if (ok) p.resolve(out); else p.reject(new Error(error));
};

export function call(fn, ...args) {
  return new Promise((resolve, reject) => {
    const id = ++seq;
    pending.set(id, { resolve, reject });
    worker.postMessage({ id, fn, args });
  });
}

/** Calls fn and parses its JSON answer; throws with the engine's message on {"error": ...}. */
export async function callJson(fn, ...args) {
  const json = JSON.parse(await call(fn, ...args));
  if (json && json.error) throw new Error(json.error);
  return json;
}
