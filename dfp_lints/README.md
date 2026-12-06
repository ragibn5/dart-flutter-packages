# dfp_lints

The lint rules shared by the packages of
[dart-flutter-packages](https://github.com/ragibn5/dart-flutter-packages):
[very_good_analysis](https://pub.dev/packages/very_good_analysis), with a few
changes.

## Overview

On top of very_good_analysis, it:

- turns on `strict-casts`, `strict-raw-types` and `strict-inference`;
- reports a few rules as errors, such as `avoid_dynamic_calls` and
  `prefer_single_quotes`, and `lines_longer_than_80_chars` as a warning;
- turns off rules that don't fit these packages, such as
  `public_member_api_docs` and `sort_constructors_first`.

See [`lib/analysis_options.yaml`](lib/analysis_options.yaml) for the full list.

## Installation

#### From pub.dev

Add this to your `pubspec.yaml`

```yaml
dev_dependencies:
  dfp_lints: ^1.0.0
```

#### Or, From Git repo

```yaml
dev_dependencies:
  dfp_lints:
    git:
      url: https://github.com/ragibn5/dart-flutter-packages.git
      path: dfp_lints
      ref: dfp_lints-1.0.0
```

## Usage

Include it from your `analysis_options.yaml`, and add only what is unique to
your package below the include:

```yaml
include: package:dfp_lints/analysis_options.yaml

analyzer:
  exclude:
    - demo/**
```

Settings in your own file override the included ones, rule by rule.
