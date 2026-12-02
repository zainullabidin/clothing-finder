from unittest.mock import Mock

from django.test import SimpleTestCase

from apps.catalog.services.serper import (
    SerperClient,
    SerperConfigurationError,
    parse_organic_results,
)


class SerperContractTests(SimpleTestCase):
    def test_payload_uses_pakistan_defaults_without_inventing_city(self):
        self.assertEqual(
            SerperClient.build_payload("women linen kurta"),
            {"q": "women linen kurta", "gl": "pk", "num": 10, "page": 1},
        )

    def test_payload_includes_selected_city(self):
        payload = SerperClient.build_payload("men formal shirt", "Lahore")
        self.assertEqual(payload["location"], "Lahore")

    def test_missing_key_prevents_request(self):
        with self.assertRaises(SerperConfigurationError):
            SerperClient(api_key="", transport=Mock()).search("kurta")

    def test_search_uses_approved_endpoint_and_server_side_header(self):
        response = Mock()
        response.raise_for_status.return_value = None
        response.json.return_value = {"organic": []}
        transport = Mock(return_value=response)

        SerperClient(api_key="secret", transport=transport).search("kurta")

        _, kwargs = transport.call_args
        self.assertEqual(kwargs["url"], "https://google.serper.dev/search")
        self.assertEqual(kwargs["headers"]["X-API-KEY"], "secret")
        self.assertNotIn("secret", kwargs["json"].values())

    def test_only_valid_organic_links_are_parsed(self):
        results = parse_organic_results(
            {
                "organic": [
                    {"title": "Kurta", "link": "https://shop.example.pk/p/1", "position": 1},
                    {"title": "Missing link"},
                ]
            }
        )
        self.assertEqual(len(results), 1)
        self.assertEqual(results[0].url, "https://shop.example.pk/p/1")

