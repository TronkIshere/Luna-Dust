// The Settings route: the shared settings panel over the title (settings_screen.gd opened from the menu).
import { onAction } from '../../shared/input';
import type { Screen } from '../../shared/screen';
import { settingsPanel } from '../../shared/settings-panel';

const screen: Screen = ({ root, signal, go }) => {
  onAction('ui_cancel', () => go('title'), signal);
  const panel = settingsPanel(
    signal,
    () => go('settings'),
    () => go('title'),
  );
  root.append(panel);
  panel.querySelector<HTMLElement>('[role="tab"]')?.focus();
};

export default screen;
