'use strict';
const Generator = require('yeoman-generator');
const { FEATURES, pascal, camel, pkgSeg } = require('../naming');

module.exports = class extends Generator {
  constructor(args, opts) {
    super(args, opts);
    this.argument('feature', { type: String, required: false, description: 'Feature name the screen belongs to' });
    this.argument('screen', { type: String, required: false, description: 'Screen name (e.g. welcome)' });
  }

  async prompting() {
    const answers = await this.prompt([
      {
        type: 'input',
        name: 'feature',
        message: 'Feature the screen belongs to (e.g. onboarding):',
        when: !this.options.feature,
      },
      {
        type: 'input',
        name: 'screen',
        message: 'Screen name (e.g. welcome):',
        when: !this.options.screen,
      },
    ]);
    this.feature = this.options.feature || answers.feature;
    this.screen = this.options.screen || answers.screen;
  }

  writing() {
    const feature = this.feature;
    const screen = this.screen;
    const ctx = {
      featureSeg: pkgSeg(feature),
      screenSeg: pkgSeg(screen),
      Pascal: pascal(screen),
    };
    const base = `${FEATURES}/${feature}/presentation/${screen}`;

    for (const suffix of ['State', 'Action', 'ViewModel', 'Screen']) {
      this.fs.copyTpl(
        this.templatePath(`${suffix}.kt.ejs`),
        this.destinationPath(`${base}/${ctx.Pascal}${suffix}.kt`),
        ctx
      );
    }

    this.log(`\n✔ Screen '${screen}' created at ${base}`);
    this.log(`  → register viewModelOf(::${ctx.Pascal}ViewModel) in the feature/core Koin module\n`);
  }
};
