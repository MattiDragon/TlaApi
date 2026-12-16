package io.github.mattidragon.tlaapi.api.recipe;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.mattidragon.tlaapi.impl.MoreCodecs;
import io.github.mattidragon.tlaapi.impl.Untyped;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public record BasicTlaRecipe (
        TlaCategory category,
        @Nullable RegistryKey<Recipe<?>> id,
        Supplier<List<TlaIngredient>> inputs,
        Supplier<List<TlaStack>> outputs,
        Supplier<List<TlaIngredient>> catalysts
) implements TlaRecipe {
    private static final MapCodec<BasicTlaRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            TlaCategory.CODEC.fieldOf("category").forGetter(BasicTlaRecipe::category),
            RegistryKey.createCodec(RegistryKeys.RECIPE).fieldOf("id").forGetter(BasicTlaRecipe::id),
            MoreCodecs.supplierOf(TlaIngredient.CODEC.listOf()).fieldOf("inputs").forGetter(BasicTlaRecipe::inputs),
            MoreCodecs.supplierOf(TlaStack.CODEC.listOf()).fieldOf("outputs").forGetter(BasicTlaRecipe::outputs),
            MoreCodecs.supplierOf(TlaIngredient.CODEC.listOf()).fieldOf("inputs").forGetter(BasicTlaRecipe::catalysts)
    ).apply(i, BasicTlaRecipe::new));
    private static final PacketCodec<RegistryByteBuf, BasicTlaRecipe> PACKET_CODEC = PacketCodec.tuple(
            TlaCategory.PACKET_CODEC, BasicTlaRecipe::category,
            RegistryKey.createPacketCodec(RegistryKeys.RECIPE), BasicTlaRecipe::id,
            MoreCodecs.supplierOf(TlaIngredient.PACKET_CODEC.collect(PacketCodecs.toList())), BasicTlaRecipe::inputs,
            MoreCodecs.supplierOf(TlaStack.PACKET_CODEC.collect(PacketCodecs.toList())), BasicTlaRecipe::outputs,
            MoreCodecs.supplierOf(TlaIngredient.PACKET_CODEC.collect(PacketCodecs.toList())), BasicTlaRecipe::catalysts,
            BasicTlaRecipe::new
    );
    public static final TlaRecipeSerializer<BasicTlaRecipe> SERIALIZER = TlaRecipeSerializer.register(Identifier.of("tla", "basic_recipe"), MAP_CODEC, PACKET_CODEC);

    public BasicTlaRecipe {
        inputs = Untyped.memoize(inputs);
        outputs = Untyped.memoize(outputs);
        catalysts = Untyped.memoize(catalysts);
    }

    @Override
    public @Nullable RegistryKey<Recipe<?>> getId() {
        return id;
    }

    @Override
    public @NotNull TlaRecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public TlaCategory getCategory() {
        return category;
    }

    @Override
    public List<TlaIngredient> getInputs() {
        return inputs.get();
    }

    @Override
    public List<TlaStack> getOutputs() {
        return outputs.get();
    }

    @Override
    public List<TlaIngredient> getCatalysts() {
        return catalysts.get();
    }

    public static Builder builder(TlaCategory category) {
        return new Builder(category);
    }

    public static final class Builder {
        private final TlaCategory category;

        private @Nullable RegistryKey<Recipe<?>> id;

        private Supplier<List<TlaIngredient>> inputs = List::of;
        private Supplier<List<TlaStack>> outputs = List::of;
        private Supplier<List<TlaIngredient>> catalysts = List::of;

        private Builder(TlaCategory category) {
            this.category = Objects.requireNonNull(category, "Recipe must have a category");
        }

        public Builder id(RegistryKey<Recipe<?>> id) {
            this.id = Objects.requireNonNull(id, "id cannot be null");
            return this;
        }

        public Builder id(Identifier id) {
            return id(RegistryKey.of(RegistryKeys.RECIPE, id));
        }

        public Builder input(Supplier<List<TlaIngredient>> inputs) {
            this.inputs = Objects.requireNonNull(inputs, "Inputs cannot be null");
            return this;
        }

        public Builder input(Collection<TlaIngredient> inputs) {
            return input(() -> inputs instanceof List l ? Untyped.cast(l) : List.copyOf(inputs));
        }

        @SuppressWarnings("unchecked")
        public Builder input(TagKey<Item>...ingredients) {
            return input(() -> Stream.of(ingredients).map(TlaIngredient::ofTag).toList());
        }

        public Builder input(Ingredient...ingredients) {
            return input(() -> Stream.of(ingredients).map(TlaIngredient::ofIngredient).toList());
        }

        public Builder input(TlaIngredient...inputs) {
            return input(() -> List.of(inputs));
        }

        public Builder input(ItemStack...inputs) {
            return input(() -> Stream.of(inputs).map(TlaStack::of).map(TlaStack::asIngredient).toList());
        }

        public Builder input(ItemConvertible...inputs) {
            return input(() -> Stream.of(inputs).map(TlaStack::of).map(TlaStack::asIngredient).toList());
        }

        public Builder output(Supplier<List<TlaStack>> outputs) {
            this.outputs = Objects.requireNonNull(outputs, "Outputs cannot be null");
            return this;
        }

        public Builder output(Collection<TlaStack> outputs) {
            return output(() -> outputs instanceof List l ? Untyped.cast(l) : List.copyOf(outputs));
        }

        public Builder output(ItemStack...outputs) {
            return output(() -> Stream.of(outputs).map(TlaStack::of).toList());
        }

        public Builder output(ItemConvertible...outputs) {
            return output(() -> Stream.of(outputs).map(TlaStack::of).toList());
        }

        public Builder catalyst(Supplier<List<TlaIngredient>> catalysts) {
            this.catalysts = Objects.requireNonNull(catalysts, "Catalysts cannot be null");
            return this;
        }

        public Builder catalyst(Collection<TlaIngredient> catalysts) {
            return catalyst(() -> List.copyOf(catalysts));
        }

        @SuppressWarnings("unchecked")
        public Builder catalyst(TagKey<Item>...ingredients) {
            return catalyst(() -> Stream.of(ingredients).map(TlaIngredient::ofTag).toList());
        }

        public Builder catalyst(Ingredient...ingredients) {
            return catalyst(() -> Stream.of(ingredients).map(TlaIngredient::ofIngredient).toList());
        }

        public Builder catalyst(TlaIngredient...catalysts) {
            return catalyst(() -> List.of(catalysts));
        }

        public Builder catalyst(ItemStack...catalysts) {
            return catalyst(() -> Stream.of(catalysts).map(TlaStack::of).map(TlaStack::asIngredient).toList());
        }

        public Builder catalyst(ItemConvertible...catalysts) {
            return catalyst(() -> Stream.of(catalysts).map(TlaStack::of).map(TlaStack::asIngredient).toList());
        }

        public TlaRecipe build() {
            return new BasicTlaRecipe(category, id, inputs, outputs, catalysts);
        }
    }
}
