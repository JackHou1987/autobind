# Contributing to AutoBind

Thanks for your interest in contributing to AutoBind! This document provides guidelines and information for contributors.

## Code of Conduct

- Be respectful and constructive in all interactions
- Focus on what is best for the community and the project
- Show empathy towards other community members

## How to Contribute

### Reporting Bugs

1. Check if the bug has already been reported in [Issues](https://atomgit.com/jackhou1987/autobind/issues)
2. If not, create a new issue with:
   - Clear, descriptive title
   - Steps to reproduce (minimal code example preferred)
   - Expected vs actual behavior
   - Environment details (Java version, OS, AutoBind version)
   - Stack trace if applicable

### Suggesting Features

1. Check existing issues and discussions first
2. Create an issue with:
   - Clear use case description
   - Proposed API/design (if applicable)
   - Why this can't be done with existing features

### Submitting Code

1. **Fork** the repository and create a feature branch:
   ```bash
   git checkout -b feature/your-feature master
   ```

2. **Make your changes**:
   - Follow existing code style (see Code Style below)
   - Add/updated tests for any changed behavior
   - Update documentation (Javadoc, README) if needed
   - Keep commits focused and atomic

3. **Test**:
   ```bash
   mvn clean install          # Full build + tests
   mvn test -pl autobind-api  # Tests only (fast iteration; most tests live in api)
   ```
   All tests must pass. Add new tests for new features/fixes.

4. **Commit**:
   - Use clear, descriptive commit messages
   - Reference issues: `fixes #123` or `closes #123`
   - Follow the existing commit message style (see git log)

5. **Push and create Pull Request**:
   ```bash
   git push origin feature/your-feature
   ```
   - Open a PR to `master`
   - Describe what changed and why
   - Link related issues

## Code Style

- **Java version**: 8+ (no Java 9+ APIs unless guarded)
- **Formatting**: 4-space indent, no tabs
- **Naming**: standard Java conventions (camelCase methods/variables, PascalCase classes)
- **Comments**: Javadoc for public APIs; inline comments for non-obvious logic
- **Imports**: no wildcard imports in new code (existing wildcard imports are tolerated)
- **Error handling**: follow existing patterns (Result<T> for conversions, exceptions for config errors)

## Architecture Overview

```
autobind-api          → AutoBind facade, AutoBindBuilder, BatchBuilder
autobind-core         → type system, converters, config, BeanMapper, bytecode gen, validation
autobind-integrations  → Excel reading (POI)
autobind-example     → examples, JMH benchmarks
```

Key concepts:
- **Two-stage conversion**: bean→map→bean for bean→bean (with direct path optimization for simple cases)
- **Converter hierarchy**: `ResolvableConverter` → `AbstractResolvableConverter` → specific converters
- **Config merge**: `ResolveConfigs.create(config, beanField)` — unconditional override semantics
- **Bytecode generation**: ByteBuddy + ASM for `DirectConversionInterceptor`, `BeanToMapInterceptor`, `MapToBeanInterceptor`

## Testing Guidelines

- Test class location: `autobind-api/src/test/java/` (facade/end-to-end), `autobind-core/src/test/java/` (pure core type resolution)
- Framework: JUnit 4 (`org.junit.Assert`, `@Test`)
- Naming: `test<Scenario>` methods, descriptive class names
- Coverage: aim for edge cases (null, empty, boundary values, DST, historical dates)
- Benchmark tests: `autobind-example/src/main/java/.../example/*Benchmark.java` (JMH)

## Release Process (Maintainers)

1. Update version in all `pom.xml` (remove `-SNAPSHOT`)
2. Update `CHANGELOG.md` with release date and changes
3. Tag: `git tag v1.x.x && git push origin v1.x.x`
4. Deploy to Maven Central:
   ```bash
   mvn clean deploy -P release -Dgpg.passphrase=...
   ```
5. Create release notes on AtomGit/GitHub
6. Update version to next `-SNAPSHOT`

## Questions?

- Open an issue for questions about contributing
- Check existing issues and CHANGELOG.md for context
- Review recent commits for implementation patterns

## License

By contributing, you agree that your contributions will be licensed under the [MIT License](LICENSE).