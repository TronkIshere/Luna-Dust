// Validates wire v2 responses with Ajv against the same contracts/wire/schema.json the Java rules check.
import Ajv2020 from 'ajv/dist/2020';

export async function responseValidator(): Promise<(value: unknown) => string[]> {
  const schema = (await (await fetch('/generated/pack/contracts/wire/schema.json')).json()) as Record<string, unknown>;
  const ajv = new Ajv2020({ strict: false, allErrors: true });
  ajv.addSchema(schema, 'wire');
  const validate = ajv.getSchema('wire#/$defs/response');
  if (!validate) throw new Error('wire schema has no response definition');
  return (value) => (validate(value) ? [] : (validate.errors ?? []).map((e) => `${e.instancePath || '/'} ${e.message ?? ''}`));
}
