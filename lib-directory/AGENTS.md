# lib-directory guide

This file provides guidance for AI agents working with code in this
module. Always follow the repository guidelines in [../AGENTS.md](../AGENTS.md).

## Module overview

The lib-directory module provides a set of common interfaces and models to provide a directory for 
an education environment e.g. persons, classes, enrollments. This module can thus have different
implementations to connect to different data sources:

* [lib-directory-openeel-http-client](../lib-directory-openeel-http-client/) http client that 
  connects to the server provided by the [app-server](../app-server/) module.
* [lib-directory-keycloak](../lib-directory-keycloak/) http client that connects to a KeyCloak
  OpenID server.
