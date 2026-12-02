import ipaddress
import socket
from urllib.parse import urlsplit, urlunsplit


class UnsafeUrlError(ValueError):
    pass


def validate_retailer_url(url, allowed_hosts, resolver=socket.getaddrinfo):
    try:
        parsed = urlsplit(url)
        port = parsed.port
    except ValueError as exc:
        raise UnsafeUrlError("Malformed retailer URL.") from exc
    hostname = (parsed.hostname or "").rstrip(".").lower()
    normalized_hosts = {host.rstrip(".").lower() for host in allowed_hosts}
    if parsed.scheme.lower() != "https" or port not in (None, 443):
        raise UnsafeUrlError("Only HTTPS port 443 targets are permitted.")
    if parsed.username or parsed.password:
        raise UnsafeUrlError("Embedded URL credentials are not permitted.")
    if not hostname or hostname not in normalized_hosts:
        raise UnsafeUrlError("Retailer host is not approved.")
    try:
        ipaddress.ip_address(hostname)
    except ValueError:
        pass
    else:
        raise UnsafeUrlError("IP-literal retailer URLs are not permitted.")
    try:
        addresses = resolver(hostname, 443, type=socket.SOCK_STREAM)
    except OSError as exc:
        raise UnsafeUrlError("Retailer host could not be resolved safely.") from exc
    if not addresses:
        raise UnsafeUrlError("Retailer host has no resolved address.")
    for address in addresses:
        ip = ipaddress.ip_address(address[4][0])
        if not ip.is_global:
            raise UnsafeUrlError("Retailer host resolves to a non-public address.")
    return urlunsplit(("https", hostname, parsed.path or "/", parsed.query, ""))
