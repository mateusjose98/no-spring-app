package com.playground.vacation.shared.adapter.in.http;

import com.playground.vacation.shared.application.security.Actor;

import io.javalin.http.Context;

/** Typed boundary between the HTTP request and application actor. */
public final class RequestActor {

  private static final String ATTRIBUTE = RequestActor.class.getName();

  private RequestActor() {
  }

  public static void set(Context context, Actor actor) {
    context.attribute(ATTRIBUTE, actor);
  }

  public static Actor required(Context context) {
    var actor = context.attribute(ATTRIBUTE);
    if (actor instanceof Actor actionActor) {
      return actionActor;
    }
    throw new IllegalStateException("Authenticated actor is required");
  }
}
