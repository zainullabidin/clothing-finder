from decimal import Decimal

from rest_framework import serializers

from apps.discovery.services.guidance import COLOUR_OPTIONS, SKIN_TONE_OPTIONS
from apps.discovery.services.search import OCCASIONS, PREDEFINED_STYLES


class SearchRequestSerializer(serializers.Serializer):
    predefined_style = serializers.CharField(required=False, allow_blank=True, allow_null=True)
    style_query = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=250
    )
    occasion = serializers.CharField(required=False, allow_blank=True, allow_null=True)
    budget_pkr = serializers.DecimalField(
        required=False,
        allow_null=True,
        max_digits=12,
        decimal_places=2,
    )
    city = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=100
    )
    page = serializers.IntegerField(required=False, default=1, min_value=1)
    page_size = serializers.IntegerField(required=False, default=20, min_value=1, max_value=20)

    def validate_predefined_style(self, value):
        cleaned = value.strip() if value else ""
        if not cleaned:
            return None
        if cleaned not in PREDEFINED_STYLES:
            raise serializers.ValidationError("Unsupported predefined style.")
        return cleaned

    def validate_occasion(self, value):
        cleaned = value.strip() if value else ""
        if not cleaned:
            return None
        if cleaned not in OCCASIONS:
            raise serializers.ValidationError("Unsupported occasion.")
        return cleaned

    def validate_budget_pkr(self, value):
        if value is None:
            return None
        if value <= Decimal("0"):
            raise serializers.ValidationError("Budget must be greater than zero PKR.")
        return value

    def validate(self, attrs):
        predefined = attrs.get("predefined_style")
        query = (attrs.get("style_query") or "").strip()
        if not predefined and not query:
            raise serializers.ValidationError(
                "Please select a predefined style or enter a style description."
            )
        attrs["style_query"] = query or None
        city = (attrs.get("city") or "").strip()
        attrs["city"] = city or None
        return attrs


class ColourGuidanceRequestSerializer(serializers.Serializer):
    colour = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=60
    )
    skin_tone = serializers.CharField(
        required=False, allow_blank=True, allow_null=True, max_length=60
    )

    def validate_colour(self, value):
        cleaned = value.strip() if value else ""
        if not cleaned:
            return None
        if cleaned not in COLOUR_OPTIONS:
            raise serializers.ValidationError("Unsupported colour guidance option.")
        return cleaned

    def validate_skin_tone(self, value):
        cleaned = value.strip() if value else ""
        if not cleaned:
            return None
        if cleaned not in SKIN_TONE_OPTIONS:
            raise serializers.ValidationError("Unsupported skin-tone guidance option.")
        return cleaned
