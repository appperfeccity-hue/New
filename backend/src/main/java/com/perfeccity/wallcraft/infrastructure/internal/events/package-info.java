/**
 * Infrastructure: events (G4 §3). No application events are published in the current implementation: all
 * cross-module interactions are synchronous calls through {@code api} interfaces (TR-01, TR-57). Events, if
 * introduced later, must not bypass module ownership (TR-58).
 */
package com.perfeccity.wallcraft.infrastructure.internal.events;
