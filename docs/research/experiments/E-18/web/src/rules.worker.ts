// Runs the TeaVM-compiled Java rules off the main thread. One request at a time, like the desktop loopback session.
export {};
interface Rules {
  putFile(path: string, text: string): void;
  readFile(path: string): string;
  start(seed: number): string;
  reply(envelope: string): string;
}
type RulesRequest = { id: number; op: 'start'; seed: number } | { id: number; op: 'reply'; envelope: string } | { id: number; op: 'save' };

let rules: Rules | undefined;

async function load(): Promise<Rules> {
  const module = (await import(/* @vite-ignore */ new URL('/generated/rules.js', self.location.origin).href)) as Rules;
  const files = (await (await fetch('/generated/pack-files.json')).json()) as string[];
  await Promise.all(files.map(async (path) => module.putFile('/pkg/' + path, await (await fetch('/generated/pack/' + path)).text())));
  return module;
}

self.onmessage = async (event: MessageEvent<RulesRequest>) => {
  const request = event.data;
  try {
    if (request.op === 'start') {
      rules = await load();
      self.postMessage({ id: request.id, ok: true, value: rules.start(request.seed) });
    } else if (!rules) {
      throw new Error('rules_not_started');
    } else if (request.op === 'reply') {
      self.postMessage({ id: request.id, ok: true, value: rules.reply(request.envelope) });
    } else {
      self.postMessage({ id: request.id, ok: true, value: rules.readFile('/save/settlements-v1.json') });
    }
  } catch (failure) {
    self.postMessage({ id: request.id, ok: false, error: String(failure) });
  }
};
