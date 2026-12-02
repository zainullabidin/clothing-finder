from rest_framework import serializers

from apps.catalog.models import Listing
from apps.catalog.serializers import ListingSerializer

from .models import Favourite


class FavouriteSerializer(serializers.ModelSerializer):
    listing_id = serializers.UUIDField(read_only=True)
    listing = ListingSerializer(read_only=True)

    class Meta:
        model = Favourite
        fields = ("id", "listing_id", "created_at", "listing")


class FavouriteCreateSerializer(serializers.Serializer):
    listing_id = serializers.UUIDField(required=True)

    def validate_listing_id(self, value):
        try:
            return Listing.objects.select_related("source").prefetch_related(
                "purchase_routes"
            ).get(pk=value)
        except Listing.DoesNotExist as exc:
            raise serializers.ValidationError("Listing does not exist.") from exc
