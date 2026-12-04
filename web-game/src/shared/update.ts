declare const __LUNA_BUILD__: string;

/** True when the host serves a different build than the one running (version.json is never cached). */
export async function newBuildLive(signal: AbortSignal): Promise<boolean> {
  try {
    const response = await fetch('/version.json', { cache: 'no-store', signal });
    if (!response.ok) return false;
    const body: unknown = await response.json();
    return typeof body === 'object' && body !== null && 'build' in body && body.build !== __LUNA_BUILD__;
  } catch {
    return false; // offline or no version file (dev server): keep playing
  }
}
