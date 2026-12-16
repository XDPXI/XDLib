package dev.xdpxi.xdlib.api.v7.dimension.gen;

import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseLayer;
import dev.xdpxi.xdlib.api.v7.dimension.worldgen.NoiseType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A density function tree. Positive density means solid. The same tree is evaluated directly by
 * native chunk generators and converted to Minecraft density function JSON for datapack backends,
 * so both platforms generate the same terrain shape.
 */
public abstract class Density {
  /** Sampling context: noise lookups by layer. */
  public interface Context {
    LayerNoise noise(NoiseLayer layer);
  }

  /** Writes the noise resource name for a layer, for JSON conversion. */
  public interface Names {
    String noiseId(NoiseLayer layer);
  }

  public abstract double eval(Context c, double x, double y, double z);

  public abstract Object toJson(Names n);

  public static Density constant(double v) {
    return new Const(v);
  }

  /** Noise of a layer. {@code yScale} is vertical stretch (0 for 2D). */
  public static Density noise(NoiseLayer layer) {
    return new Noise(layer);
  }

  public static Density gradient(double fromY, double toY, double fromValue, double toValue) {
    return new Gradient(fromY, toY, fromValue, toValue);
  }

  public Density plus(Density o) {
    return new Bin("add", this, o);
  }

  public Density plus(double v) {
    return v == 0 ? this : new Bin("add", this, constant(v));
  }

  public Density times(Density o) {
    return new Bin("mul", this, o);
  }

  public Density times(double v) {
    return v == 1 ? this : new Bin("mul", this, constant(v));
  }

  public Density min(Density o) {
    return new Bin("min", this, o);
  }

  public Density max(Density o) {
    return new Bin("max", this, o);
  }

  public Density abs() {
    return new Un("abs", this);
  }

  public Density clamp(double min, double max) {
    return new Clamp(this, min, max);
  }

  /** If this is within {@code [min, max)} returns {@code inside}, otherwise {@code outside}. */
  public Density rangeChoice(double min, double max, Density inside, Density outside) {
    return new Choice(this, min, max, inside, outside);
  }

  /** Piecewise cubic curve through the points. Same math as Minecraft's spline. */
  public Density spline(double[] locations, double[] values) {
    return new Spline(this, locations, values);
  }

  /** Marks the tree for 3D interpolation on datapack backends. Same value on native backends. */
  public Density interpolated() {
    return new Un("interpolated", this);
  }

  // ---- nodes ----

  static final class Const extends Density {
    final double v;

    Const(double v) {
      this.v = v;
    }

    public double eval(Context c, double x, double y, double z) {
      return v;
    }

    public Object toJson(Names n) {
      return v;
    }
  }

  static final class Noise extends Density {
    final NoiseLayer layer;

    Noise(NoiseLayer layer) {
      this.layer = layer;
    }

    public double eval(Context c, double x, double y, double z) {
      return c.noise(layer).sample(x, y, z);
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:noise");
      o.put("noise", n.noiseId(layer));
      o.put("xz_scale", 1.0);
      o.put("y_scale", layer.yScale);
      Density wrap = new Raw(o);
      if (layer.type == NoiseType.RIDGED) wrap = wrap.abs().times(-2).plus(1);
      else if (layer.type == NoiseType.BILLOW) wrap = wrap.abs().times(2).plus(-1);
      if (layer.min != null || layer.max != null)
        wrap =
            wrap.clamp(
                layer.min == null ? -1000 : layer.min, layer.max == null ? 1000 : layer.max);
      return wrap instanceof Raw ? o : wrap.toJson(n);
    }
  }

  /** Already converted JSON. */
  static final class Raw extends Density {
    final Object json;

    Raw(Object json) {
      this.json = json;
    }

    public double eval(Context c, double x, double y, double z) {
      throw new UnsupportedOperationException("raw JSON node");
    }

    public Object toJson(Names n) {
      return json;
    }
  }

  static final class Gradient extends Density {
    final double fy, ty, fv, tv;

    Gradient(double fy, double ty, double fv, double tv) {
      this.fy = fy;
      this.ty = ty;
      this.fv = fv;
      this.tv = tv;
    }

    public double eval(Context c, double x, double y, double z) {
      if (y <= fy) return fv;
      if (y >= ty) return tv;
      return fv + (tv - fv) * ((y - fy) / (ty - fy));
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:y_clamped_gradient");
      o.put("from_y", (long) fy);
      o.put("to_y", (long) ty);
      o.put("from_value", fv);
      o.put("to_value", tv);
      return o;
    }
  }

  static final class Bin extends Density {
    final String op;
    final Density a, b;

    Bin(String op, Density a, Density b) {
      this.op = op;
      this.a = a;
      this.b = b;
    }

    public double eval(Context c, double x, double y, double z) {
      double l = a.eval(c, x, y, z);
      double r = b.eval(c, x, y, z);
      switch (op) {
        case "add":
          return l + r;
        case "mul":
          return l * r;
        case "min":
          return Math.min(l, r);
        default:
          return Math.max(l, r);
      }
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:" + op);
      o.put("argument1", a.toJson(n));
      o.put("argument2", b.toJson(n));
      return o;
    }
  }

  static final class Un extends Density {
    final String op;
    final Density a;

    Un(String op, Density a) {
      this.op = op;
      this.a = a;
    }

    public double eval(Context c, double x, double y, double z) {
      double v = a.eval(c, x, y, z);
      return op.equals("abs") ? Math.abs(v) : v;
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:" + op);
      o.put("argument", a.toJson(n));
      return o;
    }
  }

  static final class Clamp extends Density {
    final Density a;
    final double min, max;

    Clamp(Density a, double min, double max) {
      this.a = a;
      this.min = min;
      this.max = max;
    }

    public double eval(Context c, double x, double y, double z) {
      return Math.max(min, Math.min(max, a.eval(c, x, y, z)));
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:clamp");
      o.put("input", a.toJson(n));
      o.put("min", min);
      o.put("max", max);
      return o;
    }
  }

  static final class Choice extends Density {
    final Density in, inside, outside;
    final double min, max;

    Choice(Density in, double min, double max, Density inside, Density outside) {
      this.in = in;
      this.min = min;
      this.max = max;
      this.inside = inside;
      this.outside = outside;
    }

    public double eval(Context c, double x, double y, double z) {
      double v = in.eval(c, x, y, z);
      return (v >= min && v < max) ? inside.eval(c, x, y, z) : outside.eval(c, x, y, z);
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:range_choice");
      o.put("input", in.toJson(n));
      o.put("min_inclusive", min);
      o.put("max_exclusive", max);
      o.put("when_in_range", inside.toJson(n));
      o.put("when_out_of_range", outside.toJson(n));
      return o;
    }
  }

  static final class Spline extends Density {
    final Density coord;
    final double[] loc, val, der;

    Spline(Density coord, double[] loc, double[] val) {
      if (loc.length != val.length || loc.length < 1)
        throw new IllegalArgumentException("spline needs matching, non empty arrays");
      this.coord = coord;
      this.loc = loc;
      this.val = val;
      this.der = new double[loc.length];
      for (int i = 0; i < loc.length; i++) {
        // Catmull-Rom style slope from neighbours keeps the curve smooth and monotone friendly.
        if (loc.length == 1) der[i] = 0;
        else if (i == 0) der[i] = (val[1] - val[0]) / (loc[1] - loc[0]);
        else if (i == loc.length - 1)
          der[i] = (val[i] - val[i - 1]) / (loc[i] - loc[i - 1]);
        else der[i] = (val[i + 1] - val[i - 1]) / (loc[i + 1] - loc[i - 1]);
      }
    }

    public double eval(Context c, double x, double y, double z) {
      double t = coord.eval(c, x, y, z);
      int n = loc.length;
      if (t < loc[0]) return val[0] + der[0] * (t - loc[0]);
      if (t >= loc[n - 1]) return val[n - 1] + der[n - 1] * (t - loc[n - 1]);
      int i = 0;
      while (i < n - 2 && t >= loc[i + 1]) i++;
      double w = loc[i + 1] - loc[i];
      double u = (t - loc[i]) / w;
      double f = der[i] * w - (val[i + 1] - val[i]);
      double g = -der[i + 1] * w + (val[i + 1] - val[i]);
      return lerp(u, val[i], val[i + 1]) + u * (1 - u) * lerp(u, f, g);
    }

    private static double lerp(double t, double a, double b) {
      return a + t * (b - a);
    }

    public Object toJson(Names n) {
      Map<String, Object> o = new LinkedHashMap<>();
      o.put("type", "minecraft:spline");
      Map<String, Object> s = new LinkedHashMap<>();
      s.put("coordinate", coord.toJson(n));
      List<Object> pts = new ArrayList<>();
      for (int i = 0; i < loc.length; i++) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("location", loc[i]);
        p.put("value", val[i]);
        p.put("derivative", der[i]);
        pts.add(p);
      }
      s.put("points", pts);
      o.put("spline", s);
      return o;
    }
  }
}
