import uuid

from django.conf import settings
from django.db import models


class Outfit(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.CASCADE,
        related_name="outfits",
    )
    name = models.CharField(max_length=100, default="My Outfit")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        ordering = ("-updated_at", "id")

    def __str__(self):
        return f"{self.user.email} — {self.name}"

    @property
    def item_count(self):
        return self.items.count()


class OutfitItem(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    outfit = models.ForeignKey(
        Outfit,
        on_delete=models.CASCADE,
        related_name="items",
    )
    listing = models.ForeignKey(
        "catalog.Listing",
        on_delete=models.CASCADE,
        related_name="outfit_items",
    )
    position = models.PositiveSmallIntegerField(default=0)
    added_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        ordering = ("position", "added_at")
        constraints = [
            models.UniqueConstraint(
                fields=("outfit", "listing"),
                name="outfit_item_unique_per_outfit",
            ),
        ]

    def __str__(self):
        return f"{self.outfit_id} — {self.listing_id}"
