import type { Point } from './story';
// Resolve one axis at a time, always starting from the last accepted point.
// Bound the stride so a long browser frame cannot skip a narrow obstruction.
export function advance(start: Point, dx: number, dy: number, distance: number, valid: (p: Point) => boolean): Point {
  const length = Math.hypot(dx, dy);
  if (!length) return start;
  let p = start;
  for (let left = distance; left > 0; left -= 1.5) {
    const stride = Math.min(1.5, left) / length;
    const horizontal = { x: p.x + dx * stride, y: p.y };
    if (dx && valid(horizontal)) p = horizontal;
    const vertical = { x: p.x, y: p.y + dy * stride };
    if (dy && valid(vertical)) p = vertical;
  }
  return p;
}

// Keep fractional motion between frames. Round the camera once, not each layer.
export class FollowCamera {
  private at: Point | null = null;
  reset() {
    this.at = null;
  }
  follow(target: Point, dt: number) {
    const from = this.at;
    if (!from || Math.hypot(from.x - target.x, from.y - target.y) > 180) this.at = target;
    else {
      const blend = -Math.expm1(-16 * Math.max(dt, 0));
      this.at = { x: from.x + (target.x - from.x) * blend, y: from.y + (target.y - from.y) * blend };
    }
    return { x: Math.round(this.at.x), y: Math.round(this.at.y) };
  }
}
