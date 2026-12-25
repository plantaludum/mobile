'use strict';
const fs = require('fs');
const Generator = require('yeoman-generator');
const { FEATURES, pascal, camel, pkgSeg } = require('../naming');

module.exports = class extends Generator {
  constructor(args, opts) {
    super(args, opts);
    this.argument('name', { type: String, required: false, description: 'Feature name (e.g. onboarding)' });
  }

  async prompting() {
    const answers = await this.prompt([
      {
        type: 'input',
        name: 'name',
        message: 'Feature name (e.g. onboarding):',
        when: !this.options.name,
      },
    ]);
    this.featureName = this.options.name || answers.name;
  }

  writing() {
    const name = this.featureName;
    const ctx = { seg: pkgSeg(name), Pascal: pascal(name), camel: camel(name) };
    const base = `${FEATURES}/${name}`;

    this.fs.copyTpl(
      this.templatePath('Module.kt.ejs'),
      this.destinationPath(`${base}/di/${ctx.Pascal}Module.kt`),
      ctx
    );

    // Full feature skeleton. Yeoman's mem-fs only commits files, so the empty
    // dirs are created directly on disk in end() (after the copy is flushed).
    this.emptyDirs = [
      'data/dto',
      'data/mappers',
      'data/network',
      'data/repository',
      'domain',
      'presentation',
    ].map((dir) => this.destinationPath(`${base}/${dir}`));

    this.log(`\n✔ Feature '${name}' created at ${base}`);
    this.log(`  → register ${ctx.camel}Module in core/di/initKoin.kt`);
    this.log(`  → add screens with: yo plantaludum:screen ${name} <screenName>\n`);
  }

  end() {
    for (const dir of this.emptyDirs) {
      fs.mkdirSync(dir, { recursive: true });
    }
  }
};
