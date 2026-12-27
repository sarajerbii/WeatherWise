from django.core.management.base import BaseCommand

from insights.models import RecommendationRule
from insights.services import DEFAULT_RULES


class Command(BaseCommand):
    help = "Crée (ou met à jour) les règles de recommandation par défaut. Sans danger si on le relance."

    def handle(self, *args, **options):
        created = 0
        for name, parameter, operator, threshold, category, message in DEFAULT_RULES:
            _, was_created = RecommendationRule.objects.update_or_create(
                name=name,
                defaults={
                    "parameter": parameter,
                    "operator": operator,
                    "threshold": threshold,
                    "category": category,
                    "message": message,
                    "active": True,
                },
            )
            created += int(was_created)
        if options["verbosity"] > 0:
            self.stdout.write(self.style.SUCCESS(f"{len(DEFAULT_RULES)} règles présentes ({created} créées)."))
