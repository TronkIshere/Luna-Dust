"""Write the Godot theme for the UI kit (#298, spec §4.4): game/assets/ui/ui_kit_theme.tres.

Each kit strip (game/assets/art/phase65/controls/<name>.png) holds 5 frames in the state order normal, hover, pressed,
focus, disabled. This script maps them onto Godot theme items as 9-slice StyleBoxTextures (region = one frame).
Run by tools/art/build.py after the art is copied; deterministic, so a rebuild leaves no diff.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, 'game', 'assets', 'ui', 'ui_kit_theme.tres')
STATES = ['normal', 'hover', 'pressed', 'focus', 'disabled']
# strip: (frame w, frame h, 9-slice texture margins l t r b, content margins l t r b)
KIT = {
    'panel': (24, 24, (6, 6, 6, 6), (8, 6, 8, 6)),
    'button': (32, 16, (5, 5, 5, 5), (6, 3, 6, 3)),
    'tab': (32, 14, (5, 5, 5, 2), (6, 2, 6, 2)),
    'tooltip': (16, 16, (4, 4, 4, 4), (4, 2, 4, 2)),
    'dialog': (32, 32, (6, 14, 6, 6), (8, 16, 8, 6)),
    'list_row': (32, 14, (4, 4, 4, 4), (6, 1, 6, 1)),
    'focus_frame': (16, 16, (5, 5, 5, 5), (0, 0, 0, 0)),
    'slider_track': (16, 6, (3, 2, 3, 2), (0, 3, 0, 3)),
    'slider_fill': (16, 6, (3, 2, 3, 2), (0, 3, 0, 3)),
}
ICONS = {'slider_grabber': (8, 12), 'selector_left': (8, 12), 'selector_right': (8, 12), 'toggle_off': (12, 12), 'toggle_on': (12, 12)}
TEXT, TEXT_DIM, DISABLED = 'D2D2C6', '96968A', '5A5A4E'


def color(hexstr):
    return 'Color(%s, 1)' % ', '.join('%.4g' % (int(hexstr[i:i + 2], 16) / 255) for i in (0, 2, 4))


def build():
    ext, subs, items = [], [], []
    tex_id = {}
    for name in list(KIT) + list(ICONS):
        tex_id[name] = '%d_%s' % (len(ext) + 1, name)
        ext.append('[ext_resource type="Texture2D" path="res://assets/art/phase65/controls/%s.png" id="%s"]' % (name, tex_id[name]))
    ext.append('[ext_resource type="FontVariation" path="res://assets/fonts/body_readable.tres" id="f_body"]')
    ext.append('[ext_resource type="FontVariation" path="res://assets/fonts/heading_16.tres" id="f_heading"]')
    ext.append('[ext_resource type="FontVariation" path="res://assets/fonts/body_12.tres" id="f_title"]')

    def box(name, state, center=True):
        w, h, tm, cm = KIT[name]
        sid = '%s_%s%s' % (name, state, '' if center else '_overlay')
        lines = ['[sub_resource type="StyleBoxTexture" id="%s"]' % sid]
        lines += ['content_margin_%s = %d.0' % (s, v) for s, v in zip(('left', 'top', 'right', 'bottom'), cm)]
        lines += ['texture = ExtResource("%s")' % tex_id[name]]
        lines += ['texture_margin_%s = %d.0' % (s, v) for s, v in zip(('left', 'top', 'right', 'bottom'), tm)]
        lines += ['region_rect = Rect2(%d, 0, %d, %d)' % (STATES.index(state) * w, w, h)]
        if not center:
            lines.append('draw_center = false')
        subs.append('\n'.join(lines))
        return 'SubResource("%s")' % sid

    def icon(name, state):
        w, h = ICONS[name]
        sid = '%s_%s_icon' % (name, state)
        subs.append('[sub_resource type="AtlasTexture" id="%s"]\natlas = ExtResource("%s")\nregion = Rect2(%d, 0, %d, %d)' % (
            sid, tex_id[name], STATES.index(state) * w, w, h))
        return 'SubResource("%s")' % sid

    subs.append('[sub_resource type="StyleBoxEmpty" id="empty"]\ncontent_margin_left = 2.0\ncontent_margin_top = 2.0\n'
                'content_margin_right = 2.0\ncontent_margin_bottom = 2.0')
    empty = 'SubResource("empty")'
    focus = box('focus_frame', 'focus', center=False)
    button_states = {s: box('button', s) for s in STATES if s != 'focus'}  # focus is an overlay (below)
    for t in ('Button', 'OptionButton'):
        for s in ('normal', 'hover', 'pressed', 'disabled'):
            items.append('%s/styles/%s = %s' % (t, s, button_states[s]))
        items.append('%s/styles/hover_pressed = %s' % (t, button_states['pressed']))
        items.append('%s/styles/focus = %s' % (t, box('button', 'focus', center=False) if t == 'Button' else focus))
        items += ['%s/colors/font_color = %s' % (t, color(TEXT)), '%s/colors/font_hover_color = %s' % (t, color(TEXT)),
                  '%s/colors/font_focus_color = %s' % (t, color(TEXT)), '%s/colors/font_pressed_color = %s' % (t, color(TEXT_DIM)),
                  '%s/colors/font_hover_pressed_color = %s' % (t, color(TEXT_DIM)), '%s/colors/font_disabled_color = %s' % (t, color(DISABLED))]
    items.append('OptionButton/icons/arrow = %s' % icon('selector_right', 'normal'))
    panel = box('panel', 'normal')
    items += ['Panel/styles/panel = %s' % panel, 'PanelContainer/styles/panel = %s' % panel]
    tabs = {'tab_unselected': 'normal', 'tab_hovered': 'hover', 'tab_selected': 'focus', 'tab_disabled': 'disabled'}
    tab_boxes = {k: box('tab', s) for k, s in tabs.items()}
    for t in ('TabContainer', 'TabBar'):
        items += ['%s/styles/%s = %s' % (t, k, v) for k, v in tab_boxes.items()]
        items.append('%s/styles/tab_focus = %s' % (t, focus))
        items += ['%s/colors/font_selected_color = %s' % (t, color(TEXT)), '%s/colors/font_unselected_color = %s' % (t, color(TEXT_DIM)),
                  '%s/colors/font_hovered_color = %s' % (t, color(TEXT)), '%s/colors/font_disabled_color = %s' % (t, color(DISABLED))]
    items.append('TabContainer/styles/panel = %s' % panel)
    track, fill, fill_hover = box('slider_track', 'normal'), box('slider_fill', 'normal'), box('slider_fill', 'hover')
    grab = {s: icon('slider_grabber', s) for s in ('normal', 'hover', 'disabled')}
    for t in ('HSlider',):
        items += ['%s/styles/slider = %s' % (t, track), '%s/styles/grabber_area = %s' % (t, fill),
                  '%s/styles/grabber_area_highlight = %s' % (t, fill_hover), '%s/styles/focus = %s' % (t, focus),
                  '%s/icons/grabber = %s' % (t, grab['normal']), '%s/icons/grabber_highlight = %s' % (t, grab['hover']),
                  '%s/icons/grabber_disabled = %s' % (t, grab['disabled'])]
    for s in ('normal', 'hover', 'pressed', 'hover_pressed', 'disabled'):
        items.append('CheckBox/styles/%s = %s' % (s, empty))
    items += ['CheckBox/styles/focus = %s' % focus,
              'CheckBox/icons/unchecked = %s' % icon('toggle_off', 'normal'), 'CheckBox/icons/checked = %s' % icon('toggle_on', 'normal'),
              'CheckBox/icons/unchecked_disabled = %s' % icon('toggle_off', 'disabled'),
              'CheckBox/icons/checked_disabled = %s' % icon('toggle_on', 'disabled'),
              'CheckBox/colors/font_color = %s' % color(TEXT), 'CheckBox/colors/font_disabled_color = %s' % color(DISABLED)]
    items += ['TooltipPanel/styles/panel = %s' % box('tooltip', 'normal'), 'TooltipLabel/colors/font_color = %s' % color(TEXT)]
    dialog = box('dialog', 'normal')
    items += ['PopupPanel/styles/panel = %s' % dialog, 'AcceptDialog/styles/panel = %s' % dialog]
    items += ['ItemList/styles/panel = %s' % panel, 'ItemList/styles/hovered = %s' % box('list_row', 'hover'),
              'ItemList/styles/selected = %s' % box('list_row', 'focus'), 'ItemList/styles/selected_focus = %s' % box('list_row', 'focus'),
              'ItemList/styles/cursor = %s' % focus, 'ItemList/styles/cursor_unfocused = %s' % empty, 'ItemList/styles/focus = %s' % empty,
              'ItemList/colors/font_color = %s' % color(TEXT_DIM), 'ItemList/colors/font_selected_color = %s' % color(TEXT),
              'ItemList/colors/font_hovered_color = %s' % color(TEXT)]
    items.append('Label/colors/font_color = %s' % color(TEXT))
    head = ['default_font = ExtResource("f_body")', 'default_font_size = 13', 'HeadingLabel/base_type = &"Label"',
            'HeadingLabel/font_sizes/font_size = 16', 'HeadingLabel/fonts/font = ExtResource("f_heading")',
            'TitleLabel/base_type = &"Label"', 'TitleLabel/font_sizes/font_size = 24', 'TitleLabel/fonts/font = ExtResource("f_title")']
    text = '[gd_resource type="Theme" load_steps=%d format=3]\n\n' % (len(ext) + len(subs) + 1)
    text += '\n'.join(ext) + '\n\n' + '\n\n'.join(subs) + '\n\n[resource]\n' + '\n'.join(head + items) + '\n'
    return text


def main():
    # keep the line endings the checkout already has, so a rebuild on Windows leaves no diff
    old = open(OUT, 'rb').read() if os.path.exists(OUT) else b''
    with open(OUT, 'w', encoding='utf-8', newline='\r\n' if b'\r\n' in old else '\n') as f:
        f.write(build())
    print('wrote ' + os.path.relpath(OUT, ROOT))


if __name__ == '__main__':
    main()
