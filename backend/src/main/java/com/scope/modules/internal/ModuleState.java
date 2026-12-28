package com.scope.modules.internal;

import com.scope.modules.AppModule;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * État d'un module pour l'utilisateur connecté.
 *
 * @param id module
 * @param enabled vrai s'il est affiché dans l'application
 */
@Schema(description = "État d'activation d'un module")
record ModuleState(AppModule id, boolean enabled) {
}
