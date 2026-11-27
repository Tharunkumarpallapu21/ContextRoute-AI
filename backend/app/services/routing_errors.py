class RoutingProviderUnavailable(Exception):
    """The configured routing provider cannot serve a valid route request."""


class RoutingNoRouteFound(RoutingProviderUnavailable):
    """The configured provider completed a request but found no traversable path."""
