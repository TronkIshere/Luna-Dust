import type { Point, Zone } from '../play/story';
export function landscape(view: HTMLCanvasElement): {
  load(zone: Zone['art']): void;
  draw(
    at: Point,
    facing: number,
    steps: number,
    moving: boolean,
    dt: number,
    cold: boolean,
    picked: boolean,
    animate: boolean,
  ): void;
};
