package net.wtworkshop.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.wtworkshop.material.Materials;
import net.wtworkshop.material.ToolMaterial;
import net.wtworkshop.part.PartType;
import org.jetbrains.annotations.Nullable;

/** The three materials of a modular arrow. Stored on the arrow item and on the arrow entity's pickup stack. */
public record ArrowData(String head, String shaft, String fletching) {
   public static final Codec<ArrowData> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("head").forGetter(ArrowData::head),
         Codec.STRING.fieldOf("shaft").forGetter(ArrowData::shaft),
         Codec.STRING.fieldOf("fletching").forGetter(ArrowData::fletching)
      ).apply(i, ArrowData::new));
   public static final StreamCodec<ByteBuf, ArrowData> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.STRING_UTF8, ArrowData::head,
      ByteBufCodecs.STRING_UTF8, ArrowData::shaft,
      ByteBufCodecs.STRING_UTF8, ArrowData::fletching,
      ArrowData::new);

   @Nullable public ToolMaterial headMaterial() { return Materials.get(this.head); }
   @Nullable public ToolMaterial shaftMaterial() { return Materials.get(this.shaft); }
   @Nullable public ToolMaterial fletchingMaterial() { return Materials.get(this.fletching); }

   public boolean valid() {
      return PartType.ARROW_HEAD.accepts(this.headMaterial()) && PartType.ARROW_SHAFT.accepts(this.shaftMaterial()) && PartType.FLETCHING.accepts(this.fletchingMaterial());
   }

   /**
    * Arrow stats. Vanilla arrows deal 2 base damage. The head sets damage, the shaft scales damage and speed,
    * and the fletching steadies the flight (lower spread) and adds a little speed.
    */
   public record Stats(float damage, float velocity, float spread, boolean blazing) {
      public static final Stats VANILLA = new Stats(2.0F, 1.0F, 1.0F, false);
   }

   public Stats stats() {
      if (!this.valid()) {
         return Stats.VANILLA;
      }

      var head = this.headMaterial();
      var shaft = this.shaftMaterial();
      var fletch = this.fletchingMaterial();
      float damage = (1.5F + 0.3F * head.head().attack()) * shaft.handle().attack();
      float velocity = (float)Math.sqrt(shaft.handle().speed()) * (1.0F + 0.5F * fletch.binding().speed());
      float spread = 1.0F / (1.0F + 2.0F * fletch.binding().speed());
      boolean blazing = head.traits(net.wtworkshop.material.PartRole.HEAD).containsKey(net.wtworkshop.material.Trait.BLAZING)
         || shaft.traits(net.wtworkshop.material.PartRole.HANDLE).containsKey(net.wtworkshop.material.Trait.BLAZING);
      return new Stats(damage, velocity, spread, blazing);
   }
}
