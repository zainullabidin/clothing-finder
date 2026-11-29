from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from apps.discovery.serializers import (
    ColourGuidanceRequestSerializer,
    SearchRequestSerializer,
)
from apps.discovery.services.guidance import (
    evaluate_colour_guidance,
    get_guidance_options,
)
from apps.discovery.services.search import (
    FR02_CLARIFICATION_ENABLED,
    FR02_GATE_REASON,
    OCCASIONS,
    PREDEFINED_STYLES,
    execute_clothing_search,
)


class SearchOptionsView(APIView):
    permission_classes = (permissions.AllowAny,)

    def get(self, _request):
        guidance_options = get_guidance_options()
        return Response(
            {
                "predefined_styles": list(PREDEFINED_STYLES),
                "occasions": list(OCCASIONS),
                "colour_options": guidance_options["colour_options"],
                "skin_tone_options": guidance_options["skin_tone_options"],
                "clarification": {
                    "enabled": FR02_CLARIFICATION_ENABLED,
                    "status": "provisional_disabled",
                    "reason": FR02_GATE_REASON,
                },
            },
            status=status.HTTP_200_OK,
        )


class ClothingSearchView(APIView):
    permission_classes = (permissions.AllowAny,)

    def post(self, request):
        serializer = SearchRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        payload = execute_clothing_search(**serializer.validated_data)
        return Response(payload, status=status.HTTP_200_OK)


class ColourGuidanceView(APIView):
    permission_classes = (permissions.AllowAny,)

    def get(self, request):
        serializer = ColourGuidanceRequestSerializer(data=request.query_params)
        serializer.is_valid(raise_exception=True)
        payload = evaluate_colour_guidance(**serializer.validated_data)
        return Response(payload, status=status.HTTP_200_OK)
