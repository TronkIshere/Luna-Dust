import { FollowCamera } from '../play/footsteps';
// Canvas layers adapted from the approved Canto I map renderer. All mutable
// caches belong to this scene, including NPC poses, footprints and water masks.
import waters from './ripple.json';
import windRegions from './wind.json';
export function landscape(view) {
  const camera = new FollowCamera();
  const imgs = new Map(),
    wide = false,
    onLayer = () => true,
    dist = Math.hypot;
  let z, W, H, x, y, row, steps, moving, camX, camY, cold, picked, cache;
  function bitmap(file) {
    if (!imgs.has(file)) {
      const img = new Image();
      img.src = '/world/' + file;
      imgs.set(file, img);
    }
    return imgs.get(file);
  }
  // Coordinates are in the map's logical pixels. Sample only the marked water surfaces.
  const { sin, cos, round, abs, max, min, floor, exp } = Math,
    TAU = Math.PI * 2;
  let seconds = 0,
    fxOn = true,
    seaLayer = null,
    stepsWet = [],
    lastWet = -1;
  const off = (w, h) => {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    let g = c.getContext('2d', { willReadFrequently: true });
    g.imageSmoothingEnabled = false;
    return [c, g];
  };
  function inView(x0, y0, w, h) {
    return wide || (x0 < camX + 640 && x0 + w > camX && y0 < camY + 360 && y0 + h > camY);
  }
  function makeSurface(name) {
    const file = waters.clip[name],
      img = bitmap(file.src);
    if (!img.naturalWidth) return null;
    let [w, h] = [img.naturalWidth, img.naturalHeight],
      [c, q] = off(w, h);
    q.drawImage(img, 0, 0);
    let src = q.getImageData(0, 0, w, h).data,
      buf = q.createImageData(w, h),
      D = buf.data,
      sea = name === 'sea',
      count = w * h;
    const depth = new Float32Array(count).fill(300),
      parts = [];
    for (let a = 0; a < count; a++) {
      if (src[a * 4 + 3] < 166 || (sea && src[4 * a] > src[4 * a + 1] + 2 && src[4 * a + 2] < src[4 * a] - 4)) {
        depth[a] = 0;
        continue;
      }
      let i = a % w,
        j = floor(a / w);
      const noise =
        sin(i * 0.15 + sin(j * 0.25) * 2) * 1.4 + cos(j * 0.14 + i * 0.21) * 1.2 + 1.9 * sin(i * 0.056 - j * 0.082);
      const phi = i * 0.07 + j * 0.19 + noise * 0.8;
      parts.push({ a, i, j, noise, c: cos(phi), s: sin(phi), grain: (((a * 73) ^ ((j * 31 + i) * 137)) % 127) / 127 });
    }
    for (let t = 0; t < 2; t++)
      for (let n = 0; n < count; n++) {
        let a = t ? count - n - 1 : n,
          r = t ? -1 : 1;
        if (depth[a] === 0) continue;
        let col = a % w,
          k = col - r >= 0 && col - r < w,
          up = a - w * r;
        if (k) depth[a] = min(depth[a], 1 + depth[a - r]);
        if (up >= 0 && up < count) {
          depth[a] = min(depth[a], depth[up] + 1);
          if (k) depth[a] = min(depth[a], depth[up - r] + 1.414);
          if (col + r >= 0 && col + r < w) depth[a] = min(depth[a], depth[up + r] + 1.414);
        }
      }
    for (let p of parts) {
      const d = depth[p.a],
        waterline = d * 0.164 + p.noise * 0.16 + 0.65 * sin(p.i * 0.032 + p.j * 0.011);
      p.cs = cos(waterline);
      p.sn = sin(waterline);
      p.weight = max(0, 1 - d / 55);
      p.edge = min(1, d / 6);
    }
    let stamp = -1;
    return {
      c,
      w,
      h,
      l: file.x,
      t: file.y,
      src,
      sea,
      contains(X, Y) {
        let i = round(X - file.x),
          j = round(Y - file.y);
        return i >= 0 && j >= 0 && i < w && j < h && depth[j * w + i] > 0;
      },
      draw(g, T) {
        if (!inView(file.x, file.y, w, h)) return;
        let key = floor(T * (sea ? 15 : 20));
        if (key !== stamp) {
          stamp = key;
          let phase = ((key / (sea ? 15 : 20)) * TAU) / 3.2;
          let c0 = cos(phase),
            s0 = sin(phase),
            c1 = cos(phase * 2),
            s1 = sin(phase * 2);
          for (let p of parts) {
            let { a, i, j, cs, sn, s, c: cc, grain, edge, weight } = p,
              d = depth[a];
            let swell = cs * c0 - sn * s0,
              small = s * c1 + cc * s1;
            let dx = sea ? round((3.6 * (sn * c0 + cs * s0) + 1.4 * small) * edge) : 0;
            let dy = sea ? round((1.4 * small + 2.35 * swell) * edge) : 0;
            let shade = sea ? 1 + 0.08 * small + 0.1 * swell : 1,
              light = 0;
            if (!sea) {
              for (let r of stepsWet) {
                let age = T - r.at;
                const span = z.id === 'z3' ? 0.52 : 0.8;
                if (age < 0 || age > span) continue;
                let rad = Math.hypot(i + file.x - r.x, (j + file.y - r.y) * 1.85),
                  d0 = rad - age * (z.id === 'z3' ? 16 : 27);
                if (abs(d0) < 5) {
                  let amp = (1 - age / span) * exp((-d0 * d0) / 9) * edge;
                  dy += round(1.45 * amp * sin(d0));
                  light += amp * (33 * cos(d0 * 1.2) + 7);
                }
              }
            } else {
              let crest = max(0, swell * 0.87 + small * 0.15 - 0.59 + grain * 0.14);
              let wet = max(0, 1 - d / (6 + 3 * c0 + 1.6 * small));
              let foam = crest * crest * weight * (0.35 + grain * 0.65) + wet * 0.125 * (small + 1.12);
              light += edge * min(80, foam * 305) + max(0, small * 0.77 + swell * 0.23 - 0.7) * 21;
            }
            let b = a + dy * w + dx;
            if (i + dx < 0 || i + dx >= w || b < 0 || b >= count || depth[b] === 0) b = a;
            let u = b * 4,
              v = a * 4;
            D[v] = src[u] * shade + light * 0.74;
            D[v + 1] = src[u + 1] * shade + light;
            D[v + 2] = src[u + 2] * shade + light * 0.97;
            D[v + 3] = 255;
          }
          q.putImageData(buf, 0, 0);
        }
        g.drawImage(c, file.x, file.y);
      },
    };
  }
  const poolsById = {};
  function pools() {
    return (waters.pools[z.id] || [])
      .map((p, i) => {
        let k = z.id + '-' + i;
        return (poolsById[k] ??= makeSurface(k));
      })
      .filter(Boolean);
  }
  function water(g) {
    if (!onLayer('Weathering') || !onLayer('Foundations')) return;
    const pp = pools();
    if (z.id === 'z0' && fxOn) {
      seaLayer ??= makeSurface('sea');
      seaLayer?.draw(g, seconds);
    }
    stepsWet = stepsWet.filter((k) => k.zone === z.id && seconds - k.at <= 1.15);
    for (let p of pp) {
      if (p.contains(x, y)) {
        if (fxOn && moving && seconds - lastWet > 0.17) {
          lastWet = seconds;
          stepsWet.push({ zone: z.id, x, y, at: seconds });
        }
      }
      if (fxOn && stepsWet.some((r) => p.contains(r.x, r.y) && seconds - r.at <= (z.id === 'z3' ? 0.52 : 0.8)))
        p.draw(g, seconds);
    }
  }
  function reflect(g, img, sx, sy, foot, a, b) {
    for (let p of pools()) {
      if (
        !onLayer('Weathering') ||
        !onLayer('Foundations') ||
        a < p.l - 24 ||
        a > p.l + p.w + 24 ||
        b > p.t + p.h ||
        b < p.t - 48
      )
        continue;
      const [f, m] = (p.reflect ??= off(p.w, p.h));
      m.clearRect(0, 0, p.w, p.h);
      let T = fxOn ? seconds : 0;
      for (let v = 0; v < 43; v++) {
        let Y = b + v - p.t;
        if (Y < 0 || Y >= p.h) continue;
        let y0 = foot - 1 - floor(v * 1.38);
        if (y0 < 0) break;
        let dx = 0;
        for (let r of stepsWet)
          if (
            seconds - r.at < (z.id === 'z3' ? 0.52 : 0.8) &&
            abs(a - r.x) < 16 &&
            abs(Y + p.t - r.y - (seconds - r.at) * 10) < 2
          )
            dx += round(1.9 * sin(Y * 1.7 + T * 5.3));
        m.globalAlpha = 0.86 - 0.007 * v;
        m.drawImage(img, sx, sy + y0, 64, 1, a - 32 - p.l + dx, Y, 64, 1);
      }
      m.globalAlpha = 1;
      m.globalCompositeOperation = 'destination-in';
      m.drawImage(p.c, 0, 0);
      m.globalCompositeOperation = 'source-atop';
      m.fillStyle = '#597e8470';
      m.fillRect(0, 0, p.w, p.h);
      m.globalCompositeOperation = 'source-over';
      g.drawImage(f, p.l, p.t);
    }
  }

  // Light sources reference the existing wick, window and Dust positions.
  const lightMap = {
    z0: [
      [590, 229, 24, 1],
      [600, 230, 19, 1],
    ],
    z1a: [
      [518, 442, 116, 0],
      [917, 154, 55, 1],
    ],
    z1b: [
      [384, 199, 107, 1],
      [640, 327, 43, 2],
    ],
    z1c: [
      [1201, 247, 63, 0],
      [1213, 245, 49, 0],
      [1204, 394, 59, 0],
      [1217, 390, 42, 0],
      [1223, 396, 42, 0],
    ],
    z2: [
      [298, 223, 72, 1],
      [795, 610, 78, 1],
      [1451, 316, 72, 1],
    ],
    z3: [
      [425, 222, 92, 0],
      [611, 220, 99, 0],
      [565, 248, 36, 1],
    ],
    z4: [
      [414, 246, 95, 0],
      [345, 61, 53, 0],
      [897, 624, 95, 0],
      [532, 240, 46, 0],
      [641, 242, 65, 0],
      [673, 235, 60, 0],
      [1278, 258, 94, 0],
      [1460, 258, 94, 0],
      [1498, 824, 72, 0],
      [623, 310, 41, 0],
      [682, 315, 42, 0],
      [722, 307, 48, 0],
      [922, 261, 49, 0],
      [981, 303, 68, 0],
      [1080, 652, 52, 0],
      [1238, 812, 57, 0],
      [621, 633, 72, 0],
      [325, 810, 65, 0],
    ],
    z5: [
      [1488, 180, 136, 1],
      [160, 187, 79, 0],
      [298, 76, 79, 0],
      [492, 76, 68, 0],
      [759, 201, 83, 0],
      [914, 117, 66, 0],
      [1238, 182, 70, 0],
      [1346, 110, 66, 0],
      [1764, 193, 73, 0],
      [1825, 111, 56, 0],
      [2123, 119, 74, 0],
      [2153, 181, 59, 0],
      [2003, 417, 65, 0],
      [2480, 75, 73, 0],
      [2855, 74, 70, 0],
      [2709, 416, 89, 0],
      [328, 447, 74, 0],
      [2900, 250, 80, 0],
    ],
  };
  const warm = '#f4993b',
    teal = '#76e4d7';
  function light(g, u, v, r, color, strength) {
    if (!inView(u - r, v - r, r * 2, r * 2) || strength < 0.001) return;
    g.save();
    g.globalCompositeOperation = 'screen';
    g.globalAlpha = min(0.89, strength);
    let falloff = g.createRadialGradient(u, v, 0, u, v, r);
    falloff.addColorStop(0, color);
    falloff.addColorStop(0.32, color + '8c');
    falloff.addColorStop(1, color + '00');
    g.fillStyle = falloff;
    g.fillRect(u - r, v - r, r * 2, r * 2);
    g.restore();
  }
  function sparks(g, u, v, n, spread, rise, color, period = 3, drift = 5) {
    if (!inView(u - spread, v - rise, spread * 2, rise + 30)) return;
    for (let i = 0; i < n; i++) {
      let life = (seconds / period + i * 0.618034) % 1,
        h = sin(life * Math.PI),
        ax = round(u + spread * sin(i * 7.9) + life * drift + sin(i + seconds * 2) * 3),
        ay = round(v - rise * life);
      g.globalAlpha = 0.87 * h * (0.78 + 0.22 * sin(seconds * 7 + i * 4.1));
      g.fillStyle = color;
      g.fillRect(ax, ay, i % 5 ? 1 : 2, 1);
    }
    g.globalAlpha = 1;
  }
  function air(g, plate, empty) {
    if (!fxOn || !onLayer('Landmarks') || !onLayer('Foundations')) return;
    let t = seconds;
    // Smoke follows the same gust envelope as the courtyard vines.
    if (z.id === 'z1a') {
      g.save();
      g.globalCompositeOperation = 'lighten';
      for (let i = 0; i < 91; i++) {
        let q = i / 91,
          X = 518 + round(19 * q),
          dy = round(2.2 * sin(4 * q + 1.75 * t)),
          dx = round(
            q * (4 * sin(t * 2 - 5 * q) + 2 * sin(t * 2.8 - 10 * q) + 17 * windAt(520, 425, t + 0.5 - 0.6 * q)),
          );
        g.globalAlpha = 0.8 - 0.34 * q;
        g.drawImage(plate, X - 19, 414 - i, 41, 1, X - 19 + dx, 414 - i + dy, 41, 1);
      }
      g.restore();
      sparks(g, 517, 442, 8, 13, 47, '#ffab52', 2.35, 9);
    }
    if (z.id === 'z1b') sparks(g, 383, 204, 13, 18, 49, '#b3fff3', 4.2);
    if (z.id === 'z1c') {
      // Drift with the direction of the actual shaft of light.
      for (let j = 0; j < 33; j++) {
        let f = (t * 0.109 + j * 0.38197) % 1,
          v = round(23 + 268 * f),
          u = round(884 - 125 * f + sin(13 * j) * 32 + 6 * sin(3 * j + t)),
          k = sin(f * Math.PI);
        g.globalAlpha = k * (0.6 + 0.28 * sin(j * 22 + t * 2));
        g.fillStyle = '#dee9df';
        g.fillRect(u, v, j % 4 === 0 ? 2 : 1, 1);
      }
      g.globalAlpha = 1;
    }
    // The tarpaulin is tied to the stall. Keep its silhouette and folds fixed.
    if (z.id === 'z3') {
      g.save();
      g.beginPath();
      g.rect(0, 0, W, H);
      g.moveTo(382, 140);
      g.lineTo(642, 122);
      g.lineTo(642, 176);
      g.lineTo(562, 219);
      g.lineTo(486, 218);
      g.lineTo(443, 210);
      g.lineTo(382, 178);
      g.closePath();
      g.clip('evenodd');
    }
    for (let [i, [u, v, r, k]] of (lightMap[z.id] || []).entries()) {
      if (!inView(u - r, v - r, r * 2, r * 2)) continue;
      let hearth = z.id === 'z5' && i === 0;
      if (hearth && empty) continue;
      let phase = i * 14.85 + u * 0.037;
      let energy = k
        ? 0.5 + 0.44 * sin(t * 2.1 + phase)
        : 0.47 + 0.18 * sin(t * 9 + phase) + 0.18 * sin(t * 17.3 - phase) + 0.155 * sin(t * 26 + 2 * phase);
      energy = max(0.04, energy);
      let color = k ? teal : warm;
      if (z.id === 'z0') energy *= 0.38;
      light(g, u, v, r, color, (hearth ? 0.21 : k ? 0.13 : 0.135) * energy);
      light(g, u, v, k ? 12 : 8, color, (k ? 0.47 : 0.44) * energy);
      if (z.id === 'z1c' || (z.id === 'z4' && v >= 298 && v < 320 && u < 1000)) {
        // Sample the candle profile at the wick and vary its height about the same base point.
        let dh = round(3 + energy * 6),
          ax = round(1.2 * sin(phase + 9 * t));
        g.save();
        g.globalAlpha = 0.73;
        g.globalCompositeOperation = 'lighter';
        g.drawImage(plate, u - 1, v - 4, 3, 6, u - 1 + ax, v + 2 - dh, 3, dh);
        g.restore();
      }
      if (hearth) {
        // Existing flame cycles, anchored at the grate.
        let idx = 1 + (floor(t * 10) % 3),
          im = bitmap('fx/flame_' + idx + '.png');
        let h = round(21 + 7 * energy);
        g.save();
        g.globalCompositeOperation = 'screen';
        g.globalAlpha = 0.62;
        g.drawImage(im, u - 15, v + 11 - h, 29, h);
        g.restore();
        sparks(g, 1488, 180, 9, 12, 42, '#94ecdd', 2.4, 4);
        light(g, 1489, 230, 66, teal, 0.078 * energy);
      }
      if (z.id === 'z2' || (z.id === 'z1b' && i === 0)) {
        if (z.id === 'z2') sparks(g, u, v, 12, 28, 22, '#9cdbd3', 2.8, -17);
        light(g, round(u + 18 * sin(0.9 * t + phase)), v, 6, teal, 0.4 * energy);
      }
    }
    if (z.id === 'z3') g.restore();
    if (z.id === 'z0' && !picked && onLayer('Items')) {
      let f = (t % 3.25) / 0.8;
      if (f < 1) {
        let u = round(362 + 23 * f),
          v = round(296 - 13 * f);
        light(g, u, v, 8, '#efcd90', 0.64 * sin(Math.PI * f));
        g.save();
        g.globalCompositeOperation = 'screen';
        g.globalAlpha = 0.82 * sin(Math.PI * f);
        g.drawImage(plate, 590, 228, 3, 3, u - 1, v - 1, 3, 3);
        g.restore();
      }
    }
  }

  function tileCache() {
    if (cache) return cache;
    let atlas = bitmap('art/luna.png'),
      d = bitmap('art/' + z.id + '-detail.png');
    if (!atlas.naturalWidth || !d.naturalWidth) return null;
    let [buffer, g] = off(W, H);
    for (let L of z.layers) {
      if (!onLayer(L.name)) continue;
      let sheet = L.tileset === 'luna' ? atlas : d,
        n = sheet.naturalWidth / 32;
      L.data.forEach((r, j) =>
        r.forEach((idx, i) => {
          if (idx !== null) g.drawImage(sheet, (idx % n) * 32, floor(idx / n) * 32, 32, 32, i * 32, j * 32, 32, 32);
        }),
      );
    }
    cache = buffer;
    return cache;
  }

  // Wind passes the map in world space. Regions use local, root-pinned samples from windpack.cjs.
  let gustStart = -100,
    gustZone = '',
    gustCenter = 0;

  const weather = { z0: 1, z1a: 0.87, z1c: 0.38, z2: 1, z3: 0.94, z4: 0.71 };
  const clamp01 = (a) => min(1, max(0, a));
  const ease = (a) => (1 - cos(Math.PI * clamp01(a))) * 0.5;
  function pulse(t, len) {
    if (t <= 0 || t >= len) return 0;
    let u = t / len;
    // Fast leading edge, slower return and a small elastic recoil.
    return (
      ease(u / 0.28) * (1 - ease((u - 0.35) / 0.53)) * (0.91 + 0.09 * cos((u - 0.28) * 17)) -
      0.16 * sin(Math.PI * clamp01((u - 0.79) / 0.21))
    );
  }
  function windAt(u, v, T = seconds) {
    const scale = weather[z.id] || 0;
    if (!scale) return 0;
    const delay = u / 812 + v / 2900 + 0.07 * sin(u * 0.037 + v * 0.021);
    let t = T - gustStart - (u - gustCenter) / 820;
    let called = gustZone === z.id && t >= 0 && t < 2.7 ? pulse(t, 2.7) : 0;
    const cycle = floor(T / 6.4),
      phase = T - 6.4 * cycle;
    let strength = [1, 0.61, 0.88, 0.72, 0.95][cycle % 5],
      lag = cycle === 0 ? 0 : 0.14 + 0.53 * (1 + sin(4 * cycle));
    let direction = cycle % 5 === 3 ? -0.6 : 1;
    const dt = direction === 1 ? delay : W / 812 - u / 812 + v / 2900;
    let local = phase - dt * 0.79 - lag;
    let force = direction * strength * pulse(local, 2.34 + 0.24 * cos(cycle * 9));
    if (cycle % 3 === 0 && z.id !== 'z1c') force += 0.51 * pulse(phase - 3.19 - dt * 0.64, 1.56);
    return scale * (called > 0 ? max(force, called) : force + called);
  }
  function foliage(g, foreground = false) {
    if (!fxOn || !onLayer('Foundations') || !onLayer('Landmarks') || !onLayer('Weathering')) return;
    const regions = windRegions[z.id];
    if (!regions) return;
    const img = bitmap('fx/' + z.id + '-wind.png');
    if (!img.naturalWidth) return;
    for (let [a, b, w, h, amp, sx, sy, kind] of regions) {
      if (!inView(a, b, w, h)) continue;
      let relief =
        (z.id === 'z0' && a > 180 && a < 260 && b > 350) ||
        (z.id === 'z3' && a >= 535 && a < 720 && b > 425 && b < 500);
      if (relief !== foreground || (relief && !onLayer('Relief'))) continue;

      const u = a + w / 2,
        v = b + h / 2;
      let f = windAt(u, v);
      if (kind === 'rag' && z.id === 'z1c') f = 0.79 * pulse((seconds + 0.3) % 6.4, 3.7);
      // A boot brushing immediately past the edge of a grass clump parts just that clump.
      if (moving && !['rag', 'bark', 'twigs', 'ivy'].includes(kind) && dist(x - u, y - v) < min(30, w * 0.57))
        f += 0.38 * (x >= u ? -1 : 1) * (1 - dist(x - u, y - v) / min(30, w * 0.57));
      const d = max(-2, min(6, round(f * amp * (1 + 0.055 * sin(10 * seconds + u * 0.15)))));
      if (!d) continue;
      g.drawImage(img, sx + (d > 0 ? d + 1 : d + 2) * w, sy, w, h, a, b, w, h);
    }
  }
  // Small flakes of dry leaf litter tumble just above the floor. No uniform screen particles.
  const litter = {
    z0: [
      [146, 226, 118],
      [358, 118, 94],
      [661, 388, 120],
      [211, 432, 101],
      [544, 161, 82],
    ],
    z1a: [
      [168, 232, 114],
      [388, 280, 92],
      [710, 239, 101],
      [142, 505, 110],
      [751, 527, 117],
      [462, 608, 145],
      [394, 380, 63],
    ],
    z2: [
      [23, 198, 177],
      [121, 407, 167],
      [338, 285, 112],
      [428, 471, 178],
      [610, 396, 143],
      [640, 508, 152],
      [776, 262, 187],
      [1004, 422, 180],
      [1051, 584, 148],
      [1114, 235, 173],
      [1283, 445, 187],
      [1510, 307, 143],
      [1516, 517, 177],
      [721, 593, 83],
    ],
    z3: [
      [59, 268, 104],
      [147, 403, 141],
      [303, 315, 114],
      [358, 439, 118],
      [495, 351, 111],
      [620, 420, 114],
      [691, 328, 89],
      [45, 347, 78],
    ],
    z4: [
      [145, 425, 148],
      [331, 469, 102],
      [468, 404, 74],
      [710, 469, 113],
      [848, 414, 131],
      [1065, 449, 126],
      [1306, 395, 105],
      [1465, 452, 115],
      [725, 765, 87],
    ],
  };
  function drift(g) {
    let n = 0;
    for (let [a, b, len] of litter[z.id] || []) {
      const i = n++,
        delay = (i * 0.317) % 1,
        auto = seconds % 6.4,
        manual = gustZone === z.id && seconds - gustStart >= 0 && seconds - gustStart < 3.5;
      const tau = manual
        ? seconds - gustStart - (a - gustCenter) / 820
        : auto -
          0.79 * ((floor(seconds / 6.4) % 5 === 3 ? W - a : a) / 812 + b / 2900 + 0.07 * sin(a * 0.037 + b * 0.021)) -
          (floor(seconds / 6.4) === 0 ? 0 : 0.14 + 0.53 * (1 + sin(4 * floor(seconds / 6.4))));
      const sign = !manual && floor(seconds / 6.4) % 5 === 3 ? -1 : 1;
      let t = (tau - 0.34 - delay * 0.57) / (1.73 + 0.28 * sin(i * 21));
      if (!manual && (i + floor(seconds / 6.4)) % 4 === 2) continue;
      if (t <= 0 || t >= 1 || !inView(a - 9, b - 34, len + 20, 58)) continue;
      let k = ease(t),
        u = round(a + len * (sign > 0 ? k : 1 - k)),
        v = round(b + sin(1.7 * i + 6 * t) * 4 + 8 * k * sin(5 * i));
      let arc = sin(t * Math.PI),
        height = round((3 + abs(sin(i * 5 + t * 6.5)) * (8 + (i % 3) * 6)) * arc);
      let face = cos(i * 37 + t * 13),
        dir = face > 0 ? 1 : -1;
      g.save();
      g.globalAlpha = 0.37 * arc;
      g.fillStyle = '#0e0d0b';
      g.fillRect(u - 1, v, 4, 1);
      g.globalAlpha = min(1, arc * 3) * 0.93;
      g.translate(u, v - height);
      g.fillStyle = '#3c2a1f';
      g.fillRect(-2, 0, 4, 2);
      g.fillStyle = face > 0 ? '#b1884c' : '#847040';
      g.fillRect(-2, 0, 4, 1);
      if (abs(face) > 0.35) {
        g.fillStyle = face > 0 ? '#d3b276' : '#a68c53';
        g.fillRect(0, -dir, 2, 1);
        g.fillStyle = '#79603b';
        g.fillRect(-3, dir, 2, 1);
      }
      g.restore();
    }
  }
  const seep = {
    z3: [
      [78, 175, 209, 3.2, 0.4],
      [289, 174, 209, 6.4, 2.45],
      [753, 194, 223, 6.4, 4.74],
      [814, 195, 234, 3.2, 1.7],
      [174, 174, 192, 6.4, 5.01],
    ],
    z1b: [
      [182, 187, 217, 3.2, 0.34],
      [593, 157, 204, 3.2, 1.96],
      [660, 174, 203, 6.4, 3.12],
      [53, 337, 388, 6.4, 1.37],
      [46, 270, 292, 3.2, 2.35],
    ],
    z1c: [
      [249, 117, 244, 6.4, 2.71],
      [708, 141, 277, 6.4, 0.78],
    ],
    z0: [
      [252, 57, 87, 3.2, 1.29],
      [498, 79, 112, 3.2, 0.13],
    ],
  };
  function condensation(g) {
    g.save();
    for (let [u, y0, y1, p, phase] of seep[z.id] || []) {
      if (!inView(u - 8, y0 - 4, 16, y1 - y0 + 9)) continue;
      const t = (seconds + phase) % p;
      if (t > 0.95) continue;
      if (t < 0.28) {
        g.fillStyle = '#bbdacf';
        g.globalAlpha = (0.74 * t) / 0.28;
        g.fillRect(u, y0, 1, 1 + floor(4 * t));
      } else if (t < 0.63) {
        let k = (t - 0.28) / 0.35,
          b = round(y0 + (y1 - y0) * k * k);
        g.globalAlpha = 0.75;
        g.fillStyle = '#c7e6e0';
        g.fillRect(u, b, 1, 2);
        g.globalAlpha = 0.38;
        g.fillRect(u, b - round(4 * k), 1, round(4 * k));
      } else {
        let f = (t - 0.63) / 0.32;
        g.fillStyle = '#a6bfbc';
        g.globalAlpha = 0.68 * (1 - f);
        for (let s of [-1, 1]) {
          g.fillRect(u + s * round(5 * f), y1 - round(sin(f * Math.PI) * 3), 1, 1);
          g.fillRect(u + s * round(f * 7) - 1, y1, 2, 1);
        }
      }
    }
    g.restore();
  }
  function ambience(g) {
    if (!fxOn || !onLayer('Landmarks') || !onLayer('Foundations') || !onLayer('Weathering')) return;
    condensation(g);
    drift(g);
    if (z.id === 'z1c') {
      // Thin moving cloud cover attenuates only the shaft under the breached vault.
      let t = 0.5 + 0.5 * sin((TAU * seconds) / 6.4 - 0.28);
      g.save();
      g.globalCompositeOperation = 'screen';
      for (let [radius, ax, ay] of [
        [55, 888, 36],
        [56, 865, 86],
        [62, 838, 145],
        [77, 796, 205],
        [84, 740, 263],
        [66, 686, 323],
      ]) {
        light(g, ax, ay, radius, '#c3d9d3', 0.11 * t);
      }
      g.restore();
    }
    if (z.id === 'z5') {
      for (let u of [204, 422, 845, 1183, 1663, 2038, 2638, 2886]) {
        if (!inView(u - 68, 57, 162, 261)) continue;
        for (let n = 0; n < 10; n++) {
          let t = (seconds / 6.4 + n * 0.618 + u * 0.013) % 1;
          g.globalAlpha = 0.48 * sin(Math.PI * t) ** 2 * (0.75 + 0.25 * sin(n * 17 + seconds * 1.6));
          g.fillStyle = u === 2638 ? '#b2d5be' : '#f2d4a2';
          g.fillRect(
            round(u + 55 * sin(n * 25.46 + u) + sin(2 * Math.PI * t + n) * 6 - 22 * t),
            round(74 + 171 * t),
            n % 5 ? 1 : 2,
            1,
          );
        }
      }
      g.globalAlpha = 1;
    }
  }

  // World-space foot tracks. Endpoint waits differ per actor. Source rows are S/W/E/N.
  const walks = {
    quarter_child: ['child', 999, 454, 99, 0.63, 0.94, 0.79, 3],
    quarter_old_woman: ['old_woman', 536, 380, 20, 2.17, 4.52, 4.86, 3],
    hall_porter: ['old_woman', 2631, 319, 42, 1.43, 3.77, 3.36, 0],
    hall_runner: ['julian', 1152, 286, 83, 0.46, 3.06, 1.38, 3],
    hall_scribe: ['dust_merchant', 1621, 264, 27, 1.12, 5.47, 4.51, 3],
    court_julian: ['julian', 479, 388, 33, 1.84, 6.28, 5.11, 2],
    court_alice: ['alice', 618, 409, 29, 4.58, 4.71, 4.45, 1],
  };

  const npcFrames = new Map();
  const sheetFile = (k) => (['julian', 'alice'].includes(k) ? 'actors/' + k + '.png' : 'cast/' + k + '-walk.png');
  function prepareLife(m) {
    if (windRegions[m.id]) bitmap('fx/' + m.id + '-wind.png');
    if (m.id === 'z3') bitmap(sheetFile('dust_merchant'));
    for (const o of m.objects) {
      if (walks[o.id]) bitmap(sheetFile(walks[o.id][0]));
      else if (o.type === 'npc' && (o.id.startsWith('quarter_') || o.id === 'road_dust_merchant'))
        bitmap('cast/' + o.id.replace(/^(quarter_|road_)/, '') + '.png');
    }
  }
  function pose(file, col, r, heroSize = false) {
    const key = file + '@' + col + '-' + r;
    if (npcFrames.has(key)) return npcFrames.get(key);
    const img = bitmap(file);
    if (!img.naturalWidth) return null;
    const w = heroSize ? 64 : 45,
      h = heroSize ? 60 : 65,
      cell = heroSize ? 64 : 96;
    const [c, g] = off(w, h);
    g.drawImage(img, col * 64, r * cell, 64, heroSize ? 60 : 92, 0, 0, w, h);
    c.poseKey = key;
    npcFrames.set(key, c);
    return c;
  }
  function currentNpc(o) {
    if (!fxOn || o.type !== 'npc') return o;
    const track = walks[o.id];
    if (!track) {
      if (o.id.startsWith('quarter_') || o.id === 'road_dust_merchant') {
        let t = (seconds + o.x * 0.019) % (o.id === 'road_dust_merchant' ? 6.4 : 4.38 + (o.x % 19) * 0.164);
        if (t < 1.91 || t > 3.28) return o;
        if (o.id === 'road_dust_merchant' && dist(x - o.x, y - o.y) > 58) {
          const side = x < o.x - 40 ? 1 : 2;
          if (t > 2.05 && t < 3.12) return { ...o, art: pose(sheetFile('dust_merchant'), 0, side) };
        }
        const name = o.id.replace(/^(quarter_|road_)/, '');
        return { ...o, art: pose('cast/' + name + '.png', 1, 0) };
      }
      return o;
    }
    const [who, X, Y, speed, wait, pause, rest, face] = track,
      dx = X - o.x,
      dy = Y - o.y,
      L = dist(dx, dy),
      out = L / speed;
    const loops = { quarter_child: 6.4, hall_runner: 12.8, hall_scribe: 12.8, court_julian: 12.8, court_alice: 12.8 };
    const t = (seconds % (loops[o.id] || wait + pause + rest + 2 * out)) - wait;
    let k = 0,
      r = 0,
      col = 0;
    if (t >= 0 && t < 2 * out + pause) {
      const back = t >= out + pause,
        walk = back ? t - out - pause : t;
      if (!back && t >= out) {
        r = face;
        k = 1;
      } else {
        k = back ? 1 - walk / out : walk / out;
        const q = back ? -1 : 1;
        r = abs(dy) > abs(dx) ? (q * dy > 0 ? 0 : 3) : q * dx > 0 ? 2 : 1;
        const strides = max(1, round(L / (who === 'child' ? 28 : 37)));
        col = (1 + floor((walk / out) * strides * 4)) % 4;
      }
    }
    return {
      ...o,
      x: round(o.x + dx * k),
      y: round(o.y + dy * k),
      sortY: round(o.sortY + dy * k),
      art: pose(sheetFile(who), col, r, who === 'julian' || who === 'alice'),
    };
  }
  function livingCast() {
    if (!fxOn || !onLayer('NPC') || (z.id === 'z5' && cold)) return z.objects;
    return z.objects.map(currentNpc).sort((a, b) => a.sortY - b.sortY);
  }

  const playerLight = document.createElement('canvas');
  playerLight.width = playerLight.height = 64;
  const masks = new Map();
  const lights = {
    z1a: [[511, 439]],
    z1b: [[386, 205]],
    z3: [
      [428, 222],
      [611, 222],
    ],
    z4: [
      [413, 264],
      [926, 296],
      [1293, 284],
      [1464, 262],
      [904, 625],
    ],
    z5: [
      [1488, 176],
      [1242, 179],
      [1762, 196],
      [162, 168],
      [2652, 109],
      [2123, 183],
    ],
  };
  function shadow(g, img, a, b, sx, sy, w, h, foot) {
    if (!img.poseKey && (!img.complete || !img.naturalWidth)) return;
    if (img.src?.endsWith('/awakened.png')) return;
    const key = (img.poseKey || img.src) + '_' + sx + '_' + sy;
    if (!masks.has(key)) {
      let f = document.createElement('canvas');
      f.width = w;
      f.height = h;
      let q = f.getContext('2d');
      q.drawImage(img, sx, sy, w, h, 0, 0, w, h);
      q.globalCompositeOperation = 'source-in';
      q.fillStyle = '#070710';
      q.fillRect(0, 0, w, h);
      masks.set(key, f);
    }
    let dir = 0.14,
      len = 0.14,
      limit = 220;
    for (let [lx, ly] of lights[z.id] || []) {
      if (z.id === 'z5' && cold && lx === 1488) continue;
      let d = dist(a - lx, b - ly);
      if (d < limit) {
        dir = Math.max(-0.62, Math.min(0.62, (a - lx) / 180));
        len = Math.max(-0.15, Math.min(0.28, (b - ly) / 324));
        limit = d;
      }
    }
    let sprite = masks.get(key);
    g.save();
    g.translate(a, b - 2);
    g.globalAlpha = 0.3;
    g.transform(1, 0, -dir, -len, 0, 0);
    g.drawImage(sprite, -(w >> 1), -foot);
    g.restore();
    g.save();
    g.translate(a, b - 1);
    g.globalAlpha = 0.47;
    g.scale(1, -0.08);
    g.drawImage(sprite, -(w >> 1), -foot);
    g.restore();
  }
  function render() {
    let el = view,
      g = el.getContext('2d');
    g.imageSmoothingEnabled = false;
    g.setTransform(1, 0, 0, 1, -camX, -camY);
    g.fillStyle = '#0d0e0e';
    g.fillRect(camX, camY, el.width, el.height);

    let plate = tileCache();
    if (!plate) return;
    g.drawImage(plate, 0, 0);
    let cast = livingCast();
    foliage(g);
    ambience(g);
    let empty = cold && z.id === 'z5';
    if (empty && onLayer('Foundations')) g.drawImage(bitmap('art/cut/hearth-cold.png'), ...z.patch);
    water(g);
    for (let o of cast)
      if (
        onLayer('NPC') &&
        o.type === 'npc' &&
        !empty &&
        !['quartermaster', 'registrar', 'road_dust_merchant'].includes(o.id)
      ) {
        let im = o.art || bitmap(o.image);
        shadow(g, im, o.x, o.y, 0, 0, im.width, im.height, im.height);
      }

    let drawn = false;
    function player() {
      let a = Math.round(x),
        b = Math.round(y);

      let img = bitmap('actors/awakened.png'),
        count = img.naturalWidth / 64;
      if (!count) return;
      let r = img.naturalHeight === 256 ? [0, 2, 2, 2, 3, 1, 1, 1][row] : row,
        foot = 59;
      let frame = moving ? Math.floor(steps / (count === 8 ? 9.75 : 12)) % count : 0;
      reflect(g, img, frame * 64, r * 64, foot, a, b);
      g.drawImage(img, frame * 64, r * 64, 64, 64, a - 32, b - foot, 64, 64);
      // Ambient bounce on the animated actor, independent of the source sprite.
      let strongest = 0,
        lit;
      for (let [u, v] of lights[z.id] || []) {
        if (empty && u === 1488) continue;
        let q = 1 - dist(a - u, b - v) / 180;
        if (q > strongest) {
          strongest = q;
          lit = [u, v];
        }
      }
      if (strongest > 0) {
        const [lx, ly] = lit,
          sky = z.id === 'z1b' || (z.id === 'z5' && lx === 1488);
        const buf = playerLight,
          bl = buf.getContext('2d');
        bl.clearRect(0, 0, 64, 64);
        bl.globalCompositeOperation = 'source-over';
        bl.drawImage(img, frame * 64, r * 64, 64, 64, 0, 0, 64, 64);
        bl.globalCompositeOperation = 'source-in';
        let grad = bl.createLinearGradient(
          32 + (lx - a) * 0.19,
          32 + (ly - b) * 0.22,
          32 - (lx - a) * 0.15,
          32 - (ly - b) * 0.26 + 1,
        );
        grad.addColorStop(0, sky ? '#8fc7c4' : '#d9a441');
        grad.addColorStop(1, 'transparent');
        bl.fillStyle = grad;
        bl.fillRect(0, 0, 64, 64);
        g.globalCompositeOperation = 'screen';
        g.globalAlpha = 0.25 * strongest;
        g.drawImage(buf, a - 32, b - foot);
        g.globalAlpha = 1;
        g.globalCompositeOperation = 'source-over';
      }
      drawn = true;
    }
    for (let o of cast) {
      if (o.type === 'npc' && (!onLayer('NPC') || empty)) continue;
      if (o.type === 'pickup' && (!onLayer('Items') || picked)) continue;
      if (o.type === 'scenery' && (!onLayer('Relief') || !onLayer('Landmarks') || !onLayer('Foundations'))) continue;
      let [w, h] = o.anchor_px,
        l = o.x - w,
        t = o.y - h;
      if (l > camX + el.width || l + 2 * w < camX || t > camY + el.height || o.y < camY) continue;
      if (!drawn && o.sortY > y) player();
      if (h > 60 && drawn && o.type != 'npc' && Math.abs(x - o.x) < w - 1 && y > t + 9 && y < o.y) g.globalAlpha = 0.76;
      g.drawImage(o.art || bitmap(o.image), l, t);
      g.globalAlpha = 1;
    }
    if (!drawn) player();
    foliage(g, true);
    air(g, plate, empty);
  }
  return {
    load(m) {
      if (z === m) return;
      camera.reset();
      z = m;
      W = z.world.width;
      H = z.world.height;
      cache = null;
      stepsWet = [];
      lastWet = -1;
      for (const file of [
        'art/luna.png',
        'art/' + z.id + '-detail.png',
        'actors/awakened.png',
        'fx/flame_1.png',
        'fx/flame_2.png',
        'fx/flame_3.png',
        ...z.objects.map((o) => o.image),
      ])
        bitmap(file);
      if (z.id === 'z5') bitmap('art/cut/hearth-cold.png');
      prepareLife(z);
    },
    draw(at, facing, distance, walking, elapsed, unlit, taken, animate) {
      x = at.x;
      y = at.y;
      row = facing;
      steps = distance;
      moving = walking;
      cold = unlit;
      picked = taken;
      fxOn = animate;
      if (animate) seconds += elapsed;
      const el = view;
      const cam = camera.follow(
        {
          x: Math.max(0, Math.min(W - el.width, x - el.width / 2)),
          y: Math.max(0, Math.min(H - el.height, y - el.height * 0.586)),
        },
        elapsed,
      );
      camX = cam.x;
      camY = cam.y;
      render();
    },
  };
}
