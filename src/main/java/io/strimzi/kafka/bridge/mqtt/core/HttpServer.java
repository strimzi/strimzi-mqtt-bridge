/*
 * Copyright Strimzi authors.
 * License: Apache License 2.0 (see the file LICENSE or http://apache.org/licenses/LICENSE-2.0.html).
 */
package io.strimzi.kafka.bridge.mqtt.core;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.handler.ContextHandler;
import org.eclipse.jetty.server.handler.ContextHandlerCollection;
import org.eclipse.jetty.util.Callback;

/**
 * Jetty based HTTP server used for health checks
 */
public class HttpServer {

    private static final Logger LOGGER = LogManager.getLogger(HttpServer.class);
    private static final int HTTP_PORT = 8080;

    private final Server server;
    private final Liveness liveness;
    private final Readiness readiness;

    /**
     * Constructs the health check HTTP server.
     *
     * @param liveness  Callback used for the health check.
     * @param readiness Callback used for the readiness check.
     */
    public HttpServer(Liveness liveness, Readiness readiness) {
        this.liveness = liveness;
        this.readiness = readiness;

        this.server = new Server(HTTP_PORT);

        server.setHandler(new ContextHandlerCollection(
                contextHandler("/ready", new ReadyHandler()),
                contextHandler("/healthy", new HealthyHandler())));
    }

    private static ContextHandler contextHandler(String path, Handler handler) {
        ContextHandler contextHandler = new ContextHandler();
        contextHandler.setContextPath(path);
        contextHandler.setHandler(handler);
        contextHandler.setAllowNullPathInContext(true);
        return contextHandler;
    }

    /**
     * Start the HTTP server
     */
    public void start() {
        try {
            this.server.start();
        } catch (Exception e)   {
            LOGGER.error("Failed to start the HTTP server", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Stop the HTTP server
     */
    public void stop() {
        try {
            this.server.stop();
        } catch (Exception e)   {
            LOGGER.error("Failed to stop the HTTP server", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Handler responsible for the liveness check
     */
    class HealthyHandler extends Handler.Abstract {

        @Override
        public boolean handle(Request request, Response response, Callback callback) {
            if (liveness.isAlive()) {
                response.setStatus(HttpStatus.NO_CONTENT_204);
            } else {
                response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR_500);
            }
            LOGGER.debug("Responding {} to GET /healthy", response.getStatus());
            callback.succeeded();
            return true;
        }
    }

    /**
     * Handler responsible for the readiness check
     */
    class ReadyHandler extends Handler.Abstract {

        @Override
        public boolean handle(Request request, Response response, Callback callback) {
            if (readiness.isReady()) {
                response.setStatus(HttpStatus.NO_CONTENT_204);
            } else {
                response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR_500);
            }
            LOGGER.debug("Responding {} to GET /ready", response.getStatus());
            callback.succeeded();
            return true;
        }
    }
}
