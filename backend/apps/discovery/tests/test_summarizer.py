from decimal import Decimal

from django.test import SimpleTestCase

from apps.discovery.services.summarizer import (
    DeterministicMockSummarizer,
    SearchSummarizer,
    SummarizationInput,
    build_summarization_input,
    get_search_summarizer,
)


class SearchSummarizerTests(SimpleTestCase):
    def test_factory_returns_provider_independent_mock_implementation(self):
        summarizer = get_search_summarizer()
        self.assertIsInstance(summarizer, SearchSummarizer)
        self.assertIsInstance(summarizer, DeterministicMockSummarizer)

    def test_summarizer_input_excludes_personal_account_fields(self):
        payload = build_summarization_input(
            criteria={
                "predefined_style": "Casual",
                "style_query": "linen kurta",
                "occasion": "Everyday",
                "budget_pkr": Decimal("3000.00"),
                "city": "Lahore",
            },
            match_status="EXACT_MATCH",
            exact_matches=[
                {
                    "name": "Fixture Linen Kurta",
                    "price": {"amount": "2499.00", "currency": "PKR"},
                    "stock": {"status": "UNKNOWN", "display": "NA"},
                    "source": {"name": "Fixture Retailer"},
                    "has_conflicts": False,
                    "unmet_criteria": [],
                }
            ],
            closest_alternatives=[],
            conflicts=[],
        )
        self.assertIsInstance(payload, SummarizationInput)
        serialized_repr = repr(payload).lower()
        for forbidden in ("email", "password", "token", "user_id", "google"):
            self.assertNotIn(forbidden, serialized_repr)

    def test_deterministic_mock_summary_is_truthful_for_matches_and_no_results(self):
        summarizer = DeterministicMockSummarizer()
        no_match = summarizer.summarize(
            SummarizationInput(
                criteria={
                    "predefined_style": "Formal",
                    "style_query": None,
                    "occasion": None,
                    "budget_pkr": Decimal("1500.00"),
                    "city": None,
                },
                match_status="NO_RESULTS",
                exact_match_count=0,
                closest_alternative_count=0,
                listing_facts=[],
                conflicts=[],
            )
        )
        self.assertTrue(no_match.is_mocked)
        self.assertEqual(no_match.provider_mode, "deterministic_mock")
        self.assertFalse(no_match.clarification_active)
        self.assertIn("No suitable clothing results", no_match.text)
