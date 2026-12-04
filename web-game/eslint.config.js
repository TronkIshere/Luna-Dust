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
  { ignores: ['dist', 'dist-mutant', 'results', 'public/generated', 'node_modules'] },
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
    files: ['**/*.mjs', '*.js', 'vite.config.ts'],
    extends: [tseslint.configs.recommended],
    languageOptions: { globals: globals.node },
  },
  boundary('shared', '/(app|features|render)/', 'shared must not import app, features or render'),
  boundary('render', '/(app|features)/', 'render must not import app or features'),
  boundary('features/*', String.raw`^\.\./(?!\.\./)|/app/`, 'a feature must not import another feature or app'),
);
