# Project Structure

This document provides a quick overview of the main directories in the `shortlyHQ` workspace and where primary code and resources live.

## Root
- Path: `/Users/sagar/shortlyHQ/`
- Contains:
  - `shortly/` — Java application (Spring Boot/Java project)
  - `shortly-bruno/` — Bruno API collection for testing APIs
  - `docs/` — Documentation
  - `.git/` — Git repository metadata

## `shortly/` (Java app)
- `src/main/` — Main application code
  - `java/` — Java sources
  - `resources/` — Application resources (e.g., configuration)
- `src/test/` — Test sources
- `scripts/` — Utility scripts (e.g., `start.sh`, `test.sh`, `health-check.sh`)
- `docs/` — Project-specific docs for the Java app

## `shortly-bruno/` (Bruno API collection)
- `bruno.json` — Bruno workspace configuration
- `post.bru` — Example/request collection

## Quick Reference
- Project root: `/Users/sagar/shortlyHQ/`
- Main code directory: `shortly/src/main/`
- API tests/collection: `shortly-bruno/`
