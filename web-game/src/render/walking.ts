import { pressed } from '../shared/input';
import { advance } from '../play/footsteps';
import type { Point } from '../play/story';

export class Walker {
  facing = 0;
  distance = 0;
  moving = false;
  at: Point = { x: 0, y: 0 };
  walk(dt: number, valid: (p: Point) => boolean, speed = 112) {
    const dx = Number(pressed('walk_right')) - Number(pressed('walk_left'));
    const dy = Number(pressed('walk_down')) - Number(pressed('walk_up'));
    const before = this.at;
    this.at = advance(before, dx, dy, Math.min(dt, 0.065) * speed * (pressed('walk_run') ? 1.55 : 1), valid);
    const d = Math.hypot(this.at.x - before.x, this.at.y - before.y);
    this.moving = d > 0;
    if (d) {
      this.distance += d;
      this.facing = (Math.round((Math.atan2(dx, dy) * 4) / Math.PI) + 8) % 8;
    }
    return this.moving;
  }
}
