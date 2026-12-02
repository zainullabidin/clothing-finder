import socket

from django.test import SimpleTestCase

from apps.catalog.services.url_policy import UnsafeUrlError, validate_retailer_url


def resolver_for(address):
    return lambda *_args, **_kwargs: [
        (socket.AF_INET, socket.SOCK_STREAM, 6, "", (address, 443))
    ]


class RetailerUrlPolicyTests(SimpleTestCase):
    def test_accepts_approved_public_https_target(self):
        result = validate_retailer_url(
            "https://shop.example.pk/products/1",
            allowed_hosts={"shop.example.pk"},
            resolver=resolver_for("93.184.216.34"),
        )
        self.assertEqual(result, "https://shop.example.pk/products/1")

    def test_rejects_non_https_nonstandard_port_credentials_and_ip_literals(self):
        urls = [
            "http://shop.example.pk/p/1",
            "https://shop.example.pk:444/p/1",
            "https://user:pass@shop.example.pk/p/1",
            "https://93.184.216.34/p/1",
        ]
        for url in urls:
            with self.subTest(url=url), self.assertRaises(UnsafeUrlError):
                validate_retailer_url(url, {"shop.example.pk"}, resolver_for("93.184.216.34"))

    def test_rejects_unapproved_host_and_private_resolution(self):
        with self.assertRaises(UnsafeUrlError):
            validate_retailer_url(
                "https://other.example.pk/p/1",
                {"shop.example.pk"},
                resolver_for("93.184.216.34"),
            )
        with self.assertRaises(UnsafeUrlError):
            validate_retailer_url(
                "https://shop.example.pk/p/1",
                {"shop.example.pk"},
                resolver_for("127.0.0.1"),
            )

