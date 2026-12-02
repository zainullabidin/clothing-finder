import uuid

from django.db import IntegrityError, transaction
from django.shortcuts import get_object_or_404
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import Outfit, OutfitItem
from .serializers import (
    OutfitCreateSerializer,
    OutfitItemAddSerializer,
    OutfitItemReplaceSerializer,
    OutfitSerializer,
)


class OutfitListCreateView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def get(self, request):
        outfits = (
            Outfit.objects.filter(user=request.user)
            .prefetch_related(
                "items",
                "items__listing",
                "items__listing__source",
                "items__listing__purchase_routes",
            )
        )
        return Response({"results": OutfitSerializer(outfits, many=True).data})

    def post(self, request):
        serializer = OutfitCreateSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        name = serializer.validated_data.get("name") or "My Outfit"
        with transaction.atomic():
            outfit = Outfit.objects.create(user=request.user, name=name)
        return Response(OutfitSerializer(outfit).data, status=status.HTTP_201_CREATED)


class OutfitDetailView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def _get_outfit(self, request, pk):
        return get_object_or_404(
            Outfit.objects.prefetch_related(
                "items",
                "items__listing",
                "items__listing__source",
                "items__listing__purchase_routes",
            ),
            pk=pk,
            user=request.user,
        )

    def get(self, request, pk):
        outfit = self._get_outfit(request, pk)
        return Response(OutfitSerializer(outfit).data)

    def delete(self, request, pk):
        outfit = get_object_or_404(Outfit, pk=pk, user=request.user)
        outfit.delete()
        return Response(status=status.HTTP_204_NO_CONTENT)


class OutfitItemAddView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def post(self, request, outfit_pk):
        outfit = get_object_or_404(Outfit, pk=outfit_pk, user=request.user)
        serializer = OutfitItemAddSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        listing = serializer.validated_data["listing_id"]

        created = False
        try:
            with transaction.atomic():
                next_position = outfit.items.count()
                item, created = OutfitItem.objects.get_or_create(
                    outfit=outfit,
                    listing=listing,
                    defaults={"position": next_position},
                )
        except IntegrityError:
            item = OutfitItem.objects.get(outfit=outfit, listing=listing)

        # Refresh outfit to get updated_at
        outfit.refresh_from_db()
        response_status = status.HTTP_201_CREATED if created else status.HTTP_200_OK
        return Response(
            OutfitSerializer(
                Outfit.objects.prefetch_related(
                    "items", "items__listing", "items__listing__source",
                    "items__listing__purchase_routes",
                ).get(pk=outfit.pk)
            ).data,
            status=response_status,
        )


class OutfitItemRemoveView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def delete(self, request, outfit_pk, item_pk):
        outfit = get_object_or_404(Outfit, pk=outfit_pk, user=request.user)
        item = get_object_or_404(OutfitItem, pk=item_pk, outfit=outfit)
        item.delete()
        return Response(status=status.HTTP_204_NO_CONTENT)


class OutfitItemReplaceView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def patch(self, request, outfit_pk, item_pk):
        outfit = get_object_or_404(Outfit, pk=outfit_pk, user=request.user)
        item = get_object_or_404(OutfitItem, pk=item_pk, outfit=outfit)

        serializer = OutfitItemReplaceSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        new_listing = serializer.validated_data["new_listing_id"]

        # Decline silently if replacing with the same listing.
        if item.listing_id == new_listing.id:
            return Response(
                OutfitSerializer(
                    Outfit.objects.prefetch_related(
                        "items", "items__listing", "items__listing__source",
                        "items__listing__purchase_routes",
                    ).get(pk=outfit.pk)
                ).data
            )

        try:
            with transaction.atomic():
                old_position = item.position
                item.delete()
                new_item, _ = OutfitItem.objects.get_or_create(
                    outfit=outfit,
                    listing=new_listing,
                    defaults={"position": old_position},
                )
        except IntegrityError:
            # new_listing already in outfit; just remove old item.
            item.delete()

        outfit.refresh_from_db()
        return Response(
            OutfitSerializer(
                Outfit.objects.prefetch_related(
                    "items", "items__listing", "items__listing__source",
                    "items__listing__purchase_routes",
                ).get(pk=outfit.pk)
            ).data
        )
