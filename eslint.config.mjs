import { defineConfig, globalIgnores } from "eslint/config";
import nextVitals from "eslint-config-next/core-web-vitals";
import nextTs from "eslint-config-next/typescript";

const eslintConfig = defineConfig([
  ...nextVitals,
  ...nextTs,
  {
    rules: {
      // Aplikasi ini SPA statis: hidrasi localStorage dan fetch data memang lewat effect.
      "react-hooks/set-state-in-effect": "off",
      "react-hooks/refs": "off",
      // Gambar berasal dari CDN pihak ketiga; next/image tidak dipakai.
      "@next/next/no-img-element": "off",
    },
  },
  globalIgnores([".next/**", "out/**", "build/**", "next-env.d.ts", "android/**"]),
]);

export default eslintConfig;