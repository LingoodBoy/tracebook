const { existsSync } = require("node:fs");
const { homedir } = require("node:os");
const { join } = require("node:path");

const config = join(homedir(), ".config/prettier-java/.prettierrc.json");

module.exports = {
  overrides: existsSync(config)
    ? [{ files: "**/*.java", options: require(config) }]
    : [],
};
