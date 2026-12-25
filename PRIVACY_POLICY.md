# Nova Builder Privacy Policy

**Effective date:** 25 December 2026  
**Project:** Nova Builder  
**Publisher:** NayaGramPlatform

This document explains, at a high level, how Nova Builder may process information when you use the app and its optional connected services. It must be reviewed against the exact production configuration before being used as the final legal policy for a public release.

## 1. Information that may be processed

Depending on the features you choose and the services enabled in your build, Nova Builder may process:

- **Account information:** authentication identifiers and basic account details returned by the configured sign-in provider.
- **Project information:** project names, configuration, source files, assets and generated-app settings that you choose to save or send to a connected service.
- **Build information:** build target, job status, timestamps, diagnostic output and build artifacts needed to provide build history and downloads.
- **Support messages:** information you include when opening an issue or contacting the project maintainers.

Do not include passwords, private keys, keystore files, access tokens or other secrets in issue reports or public project files.

## 2. Where information may be processed

Depending on your configuration and actions:

- **Firebase services** may provide authentication, database storage, app integrity checks and related application services.
- **GitHub** may receive repository content or build requests when you explicitly use GitHub integration or GitHub Actions.
- **A configured remote build service** may receive the Android project archive and build settings when you request a remote build.
- **An enabled AI service** may receive the code, error text or prompt that you submit to its assistant feature.

These providers process information under their own terms and privacy policies. Review the providers' policies before connecting an account or sending project content.

## 3. Project files and build submissions

Project files are not automatically published as public repositories by this policy. They may be transmitted when you choose an integration or build action that requires it. Only send source code and assets that you have the right to use. Avoid placing personal or confidential information in app source files.

## 4. Signing credentials and secrets

Signing credentials are sensitive. Nova Builder is designed to keep local signing material in app-private storage and protect stored passwords using Android Keystore encryption. Never commit keystores, passwords, API keys or access tokens to a repository. A remote build deployment must be configured so signing secrets are isolated from untrusted project build scripts. Do not assume every third-party or self-hosted deployment has the same protections; review its configuration.

## 5. Sharing and disclosure

Information may be shared with the service providers required for a feature you choose, with repository collaborators when you publish content to a shared repository, or when disclosure is required by law. The project does not promise that information sent to third-party services is controlled solely by Nova Builder.

## 6. Retention and deletion

Retention depends on the configured Firebase project, GitHub account/repository, remote build host and any enabled AI provider. Build artifacts and logs may remain on those services according to their configured retention rules. To request deletion, use the relevant provider's account or data controls and contact the project maintainer through the official repository for project-specific questions. A deletion request cannot remove copies already retained by independent providers or repository history.

## 7. Children's privacy

Nova Builder is a developer tool, not a service designed to collect personal information from children. If you believe a child has submitted personal information through a project channel, contact the maintainer so the report can be reviewed.

## 8. Security

No internet-connected service can guarantee absolute security. Use trusted networks, keep the app and connected services updated, use strong unique credentials, and never share signing secrets or private access tokens.

## 9. Changes to this policy

This policy may be updated when app features, providers or data practices change. The latest version will be published in this repository with its revision history.

## 10. Contact

For privacy questions, contact the project maintainer through [Nova Builder's GitHub repository](https://github.com/NayaGramPlatform/NovaBuilder) or open a [private vulnerability/security report where GitHub offers that option](https://github.com/NayaGramPlatform/NovaBuilder/security/advisories/new).

---

**Important:** This repository document is a project privacy notice, not legal advice. Before publishing Nova Builder on an app store, verify every statement against the actual Firebase rules, analytics/crash-reporting settings, AI provider configuration, backend logs, data retention settings and account-deletion process. Add a dedicated support email and any legally required business/contact details before public release.
