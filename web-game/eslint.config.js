import js from '@eslint/js';
import globals from 'globals';
import tseslint from 'typescript-eslint';

// Allowed imports (CONVENTIONS.md �2): shared and render never import app or features; a feature never imports app
// or another feature. app wires everything. Paths are matched as written in the import.
const boundary = (from, regex, message) => ({
  files: [`src/${from}/**/*.ts`],
  rules: { 'no-restricted-imports': ['error', { patterns: [{ regex, message }] }] },
});

export default tseslint.config(
  {
    ignores: ['dist', 'dist-mutant', 'results', 'public/generated', 'node_modules', 'rules/target', 'deploy/releases'],
  },
  js.configs.recommended,
  {
    files: ['src/**/*.ts'],
    extends: [tseslint.configs.strictTypeChecked],
    languageOptions: { parserOptions: { projectService: true, tsconfigRootDir: import.meta.dirname } },
    rules: {
      '@typescript-eslint/restrict-template-expressions': ['error', { allowNumber: true }],
      '@typescript-eslint/no-confusing-void-expression': ['error', { ignoreArrowShorthand: true }],
    },
  },
  {
    files: ['**/*.mjs', '*.js', 'public/*.js', 'vite.config.ts'],
    extends: [tseslint.configs.recommended],
    languageOptions: { globals: globals.node },
  },
  {
    files: ['public/sw.js', 'src/render/landscape.js'],
    languageOptions: { globals: { ...globals.serviceworker, ...globals.browser } },
  },
  boundary('shared', '/(app|features|render)/', 'shared must not import app, features or render'),
  boundary('render', '/(app|features)/', 'render must not import app or features'),
  boundary('local', '/(app|features|render)/', 'local must not import app, features or render'),
  boundary('play', '/(app|features)/', 'play must not import app or features'),
  boundary('features/*', String.raw`^\.\./(?!\.\./)|/app/`, 'a feature must not import another feature or app'),
);
