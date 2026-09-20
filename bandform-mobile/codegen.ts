import type { CodegenConfig } from "@graphql-codegen/cli";

// Mirrors bandform-web/codegen.ts: generate typed GraphQL documents from the
// backend schema. The backend source must be present at build time.
const config: CodegenConfig = {
  schema: "../bandform-backend/src/main/resources/graphql/schema.graphqls",
  documents: ["src/**/*.{ts,tsx}"],
  generates: {
    "./src/gql/": {
      preset: "client",
      presetConfig: {
        fragmentMasking: false,
      },
    },
  },
  ignoreNoDocuments: true,
};

export default config;
