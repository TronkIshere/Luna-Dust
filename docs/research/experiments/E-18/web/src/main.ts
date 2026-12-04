// Spike: Java Sanctuary state from the rules Worker, checked against the wire contract, drawn as DOM and Phaser.
import Phaser from 'phaser';
import { responseValidator } from './contract';

interface Member { id: string; role: string; level: number; stress: number; status: string }
interface SpikeResult { contentHash: string; contractErrors: string[]; roster: Member[]; animation?: { key: string; frames: number[]; origin: [number, number] } }
declare global { interface Window { spike?: SpikeResult | { error: string }; game?: Phaser.Game } }

const worker = new Worker(new URL('./rules.worker.ts', import.meta.url), { type: 'module' });
let next = 0;
function call(message: Record<string, unknown>): Promise<string> {
  const id = ++next;
  return new Promise((resolve, reject) => {
    const listener = (event: MessageEvent<{ id: number; ok: boolean; value?: string; error?: string }>) => {
      if (event.data.id !== id) return;
      worker.removeEventListener('message', listener);
      if (event.data.ok && event.data.value !== undefined) resolve(event.data.value);
      else reject(new Error(event.data.error ?? 'worker_failed'));
    };
    worker.addEventListener('message', listener);
    worker.postMessage({ id, ...message });
  });
}

class Street extends Phaser.Scene {
  constructor(private readonly done: (animation: SpikeResult['animation']) => void) { super('street'); }
  preload(): void {
    this.load.atlas('barber', '/generated/sprites/barber.png', '/generated/sprites/barber.json');
    this.load.json('barber-anims', '/generated/sprites/barber.anims.json');
  }
  create(): void {
    const list = this.cache.json.get('barber-anims') as { key: string; frames: { frame: string; duration: number }[]; repeat: number }[];
    for (const anim of list) {
      this.anims.create({ key: anim.key, repeat: anim.repeat,
        frames: anim.frames.map(({ frame, duration }) => ({ key: 'barber', frame, duration })) });
    }
    const sprite = this.add.sprite(160, 120, 'barber').play('walk_S');
    sprite.setScale(2);
    this.add.circle(160, 120, 2, 0xe0b050); // the Godot node position: the feet must sit on it
    // ?heavy=N adds N animated walkers: the frame-time probe for the performance baseline.
    const heavy = Number(new URLSearchParams(location.search).get('heavy') ?? 0);
    for (let i = 0; i < heavy; i++) {
      const anim = list[i % list.length]!;
      this.add.sprite(8 + ((i * 37) % 304), 20 + ((i * 53) % 150), 'barber').play({ key: anim.key, startFrame: i % 4 }).setScale(0.75);
    }
    const first = list.find((a) => a.key === 'walk_S');
    this.done({ key: 'walk_S', frames: first?.frames.map((f) => f.duration) ?? [], origin: [sprite.originX, sprite.originY] });
  }
}

async function run(): Promise<void> {
  const status = document.querySelector('#status')!;
  const contentHash = await call({ op: 'start', seed: 11 });
  const raw = JSON.parse(await call({ op: 'reply', envelope: JSON.stringify({ type: 'query_request', session_id: 'sanctuary',
    request_id: 'r-1', versions: { contract: 'v2', rules: 'p3', content: 'p3' }, query: { type: 'get_sanctuary' } }) })) as Record<string, unknown>;
  if (new URLSearchParams(location.search).has('tamper')) delete raw['versions']; // deliberate contract failure
  const contractErrors = (await responseValidator())(raw);
  const view = raw['view'] as { roster?: Member[] } | undefined;
  const roster = contractErrors.length === 0 ? view?.roster ?? [] : [];
  status.textContent = contractErrors.length === 0 ? `Content ${contentHash.slice(0, 12)}… · contract v2 valid`
    : `Rejected response: ${contractErrors.join('; ')}`;
  document.querySelector('#roster')!.replaceChildren(...roster.map((m) => {
    const item = document.createElement('li');
    item.textContent = `${m.id} · ${m.role} · level ${m.level} · stress ${m.stress} · ${m.status}`;
    return item;
  }));
  const animation = await new Promise<SpikeResult['animation']>((resolve) => {
    window.game = new Phaser.Game({ type: Phaser.AUTO, parent: 'game', width: 320, height: 180, pixelArt: true,
      backgroundColor: '#1b1626', zoom: 2, scene: new Street(resolve) });
  });
  window.spike = animation ? { contentHash, contractErrors, roster, animation } : { contentHash, contractErrors, roster };
}

run().catch((failure: unknown) => { window.spike = { error: String(failure) }; });
