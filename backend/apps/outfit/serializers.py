from rest_framework import serializers

from apps.catalog.models import Listing, RetailerSource
from apps.catalog.serializers import ListingSerializer
from apps.catalog.services.search import _is_in_clothing_scope

from .models import Outfit, OutfitItem


def _validate_eligible_clothing_listing(value, ineligible_message: str) -> Listing:
    try:
        listing = (
            Listing.objects.select_related("source")
            .prefetch_related("facts")
            .get(pk=value)
        )
    except Listing.DoesNotExist as exc:
        raise serializers.ValidationError("Listing not found.") from exc

    if (
        listing.source.access_status != RetailerSource.AccessStatus.APPROVED
        or not listing.source.extraction_enabled
    ):
        raise serializers.ValidationError(ineligible_message)

    fact_texts = [
        f"{fact.field_name} {fact.value}"
        for fact in listing.facts.all()
        if fact.value not in (None, "", [])
    ]
    if not _is_in_clothing_scope(listing, fact_texts):
        raise serializers.ValidationError(ineligible_message)

    return listing


class OutfitItemSerializer(serializers.ModelSerializer):
    listing = ListingSerializer(read_only=True)

    class Meta:
        model = OutfitItem
        fields = ("id", "listing", "position", "added_at")


class OutfitSerializer(serializers.ModelSerializer):
    items = OutfitItemSerializer(many=True, read_only=True)
    item_count = serializers.IntegerField(read_only=True)

    class Meta:
        model = Outfit
        fields = ("id", "name", "item_count", "created_at", "updated_at", "items")


class OutfitCreateSerializer(serializers.Serializer):
    name = serializers.CharField(max_length=100, required=False, allow_blank=True)


class OutfitItemAddSerializer(serializers.Serializer):
    listing_id = serializers.UUIDField()

    def validate_listing_id(self, value):
        return _validate_eligible_clothing_listing(
            value, "This listing is not eligible for outfits."
        )


class OutfitItemReplaceSerializer(serializers.Serializer):
    new_listing_id = serializers.UUIDField()

    def validate_new_listing_id(self, value):
        return _validate_eligible_clothing_listing(
            value, "The replacement listing is not eligible for outfits."
        )
