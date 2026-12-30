package com.ghostipedia.cosmiccore.common.data;

import com.ghostipedia.cosmiccore.api.registries.CosmicRegistration;
import com.ghostipedia.cosmiccore.common.data.lang.CosmicLangHandler;
import com.ghostipedia.cosmiccore.common.data.tag.CosmicTagsHandler;

import com.gregtechceu.gtceu.api.registry.registrate.provider.GTLangProvider;
import com.gregtechceu.gtceu.core.mixins.registrate.LanguageProviderAccessor;
import com.gregtechceu.gtceu.core.mixins.registrate.RegistrateDataProviderAccessor;

import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateLangProvider;

public class CosmicCoreDatagen {

    public static void init() {
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, CosmicTagsHandler::initItem);
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, CosmicTagsHandler::initBlock);
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.FLUID_TAGS, CosmicTagsHandler::initFluid);
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.ENTITY_TAGS, CosmicTagsHandler::initEntity);
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.LANG,
                p -> CosmicLangHandler.init((GTLangProvider) p));
        CosmicRegistration.REGISTRATE.addDataGenerator(ProviderType.GENERIC_CLIENT, providers -> providers.add(
                data -> new RegistrateLangProvider(CosmicRegistration.REGISTRATE, data.output()) {

                    @Override
                    protected void addTranslations() {
                        var lang = RegistrateDataProviderAccessor.gtceu$getTypes().get("lang");
                        var english = CosmicRegistration.REGISTRATE.getDataProvider(lang).orElseThrow();
                        ((LanguageProviderAccessor) english).gtceu$getData().forEach(this::add);
                        ((LanguageProviderAccessor) this).gtceu$getData().clear();
                    }
                }));
    }
}
