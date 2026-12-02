from django.db import IntegrityError, transaction
from django.shortcuts import get_object_or_404
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import Favourite
from .serializers import FavouriteCreateSerializer, FavouriteSerializer


class FavouriteListCreateView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def get(self, request):
        favourites = (
            Favourite.objects.filter(user=request.user)
            .select_related("listing", "listing__source")
            .prefetch_related("listing__purchase_routes")
        )
        return Response({"results": FavouriteSerializer(favourites, many=True).data})

    def post(self, request):
        serializer = FavouriteCreateSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        listing = serializer.validated_data["listing_id"]

        created = False
        try:
            with transaction.atomic():
                favourite, created = Favourite.objects.get_or_create(
                    user=request.user,
                    listing=listing,
                )
        except IntegrityError:
            favourite = Favourite.objects.get(user=request.user, listing=listing)

        response_status = status.HTTP_201_CREATED if created else status.HTTP_200_OK
        return Response(FavouriteSerializer(favourite).data, status=response_status)


class FavouriteDetailView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def delete(self, request, pk):
        favourite = get_object_or_404(Favourite, pk=pk, user=request.user)
        favourite.delete()
        return Response(status=status.HTTP_204_NO_CONTENT)
