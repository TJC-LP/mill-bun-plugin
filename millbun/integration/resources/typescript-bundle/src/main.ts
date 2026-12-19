import { readFileSync } from "node:fs";
// A bare root-relative specifier: resolved through the generated tsconfig (baseUrl before
// TypeScript 7, the catch-all `paths` entry after).
import { format } from "src/format";

const configUrl = new URL("./resources/nested/config.json", import.meta.url);
const config = JSON.parse(readFileSync(configUrl, "utf8")) as { message: string };

console.log(format(config.message));
