from pathlib import Path

from django.test import SimpleTestCase

from apps.catalog.services.extractor import extract_product
from apps.catalog.services.normalizer import normalize_product


FIXTURES = Path(__file__).parent / "fixtures"


class ProductExtractionTests(SimpleTestCase):
    def test_jsonld_has_priority_and_preserves_available_facts(self):
        html = (FIXTURES / "product_jsonld.html").read_text()
        extracted = extract_product(html, "https://shop.example.pk/products/linen-kurta")
        self.assertEqual(extracted["name"].value, "Linen Kurta")
        self.assertEqual(extracted["name"].method, "json_ld")
        self.assertEqual(extracted["price_amount"].value, "2499.00")
        self.assertEqual(extracted["currency"].value, "PKR")
        self.assertEqual(extracted["stock_status"].value, "IN_STOCK")

    def test_metadata_fallback_resolves_relative_purchase_link(self):
        html = (FIXTURES / "product_metadata.html").read_text()
        extracted = extract_product(html, "https://shop.example.pk/category/shirts")
        self.assertEqual(extracted["name"].value, "Cotton Shirt")
        self.assertEqual(extracted["price_amount"].value, "1800")
        self.assertEqual(
            extracted["purchase_url"].value,
            "https://shop.example.pk/products/cotton-shirt",
        )

    def test_missing_stock_normalizes_to_unknown_and_missing_price_stays_null(self):
        product = normalize_product(
            {
                "name": "Unpriced Kurta",
                "image_url": "https://images.example.pk/k.jpg",
                "purchase_url": "https://shop.example.pk/p/k",
            }
        )
        self.assertEqual(product.stock_status, "UNKNOWN")
        self.assertIsNone(product.price_amount)
        self.assertIsNone(product.currency)

    def test_shoes_accessories_missing_image_or_route_are_ineligible(self):
        cases = [
            {"name": "Running Shoes", "image_url": "https://i/x", "purchase_url": "https://s/x"},
            {"name": "Leather Handbag", "image_url": "https://i/x", "purchase_url": "https://s/x"},
            {"name": "Linen Kurta", "purchase_url": "https://s/x"},
            {"name": "Linen Kurta", "image_url": "https://i/x"},
        ]
        for candidate in cases:
            with self.subTest(candidate=candidate):
                self.assertIsNone(normalize_product(candidate))

    def test_conflicting_observations_are_retained(self):
        product = normalize_product(
            {
                "name": "Kurta",
                "image_url": "https://images.example.pk/k.jpg",
                "purchase_url": "https://shop.example.pk/p/k",
                "price_observations": [
                    {"value": "2000", "currency": "PKR", "method": "json_ld"},
                    {"value": "2500", "currency": "PKR", "method": "metadata"},
                ],
            }
        )
        self.assertTrue(product.has_conflicts)
        self.assertEqual(len(product.facts), 2)

