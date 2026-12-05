package com.ropa.app.data.remote

import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Built-in demo catalogue: unknown Egyptian local brands + products so the
 * app is fully explorable with NO backend, NO images hosted anywhere and NO
 * cost. Prices are EGP; style tags feed the personalised home feed.
 * (Real data replaces this automatically once supabase.url is configured.)
 */
@Singleton
class FakeCatalogRemoteDataSource @Inject constructor() : CatalogRemoteDataSource {

    private val now = System.currentTimeMillis()

    private val brands = listOf(
        BrandEntity(
            id = "brand_nour",
            name = "نُور ستوديو",
            nameEn = "Noor Studio",
            bio = "قطع كتان مصنوعة يدويًا في وسط القاهرة. قصّات واسعة وألوان هادئة.",
            city = "القاهرة",
            phone = "+201001112233",
            whatsapp = "201001112233",
            email = "hello@noorstudio.eg",
            instagram = "noorstudio.eg",
            website = "https://noorstudio.eg",
            policyShipping = "الشحن لكل محافظات مصر خلال 2-4 أيام عمل. الشحن مجاني للطلبات فوق 1500 ج.م.",
            policyReturns = "الاستبدال والإرجاع خلال 14 يومًا بالفاتورة الأصلية والقطعة بحالتها.",
            policyPrivacy = "نستخدم بياناتك فقط لتنفيذ الطلبات ولا نشاركها مع أي طرف ثالث.",
            rating = 4.7,
            productCount = 4,
            updatedAt = now,
        ),
        BrandEntity(
            id = "brand_sikka",
            name = "سكة ٩",
            nameEn = "Sekka 9",
            bio = "ستريت وير مصري بإلهام من شوارع الإسكندرية. طباعات محدودة لكل موسم.",
            city = "الإسكندرية",
            phone = "+201122233445",
            whatsapp = "201122233445",
            email = "team@sekka9.com",
            instagram = "sekka9",
            policyShipping = "الشحن خلال 3 أيام عمل داخل مصر، و7 أيام للطلبات الخارجية.",
            policyReturns = "استبدال المقاسات مجانًا خلال 7 أيام من الاستلام.",
            policyPrivacy = "بياناتك محفوظة ومشفّرة ولا نرسل إعلانات دون موافقتك.",
            rating = 4.5,
            productCount = 4,
            updatedAt = now,
        ),
        BrandEntity(
            id = "brand_delta",
            name = "دلتا نيت",
            nameEn = "Delta Knit",
            bio = "تريكو وحياكة من قطن مصري 100% من مصانع المنصورة.",
            city = "المنصورة",
            phone = "+201055566778",
            whatsapp = "201055566778",
            email = "orders@deltaknit.eg",
            instagram = "deltaknit",
            policyShipping = "التوصيل خلال 2-5 أيام عمل. الدفع عند الاستلام متاح.",
            policyReturns = "إرجاع خلال 14 يومًا لعدم الرضا، مع خصم 0 رسوم إن كانت القطعة سليمة.",
            policyPrivacy = "لا نحتفظ بأرقام البطاقات. جميع الدفعات عبر بوابة معتمدة.",
            rating = 4.3,
            productCount = 3,
            updatedAt = now,
        ),
        BrandEntity(
            id = "brand_khayt",
            name = "خيط",
            nameEn = "Khayt",
            bio = "حقائب وإكسسوارات جلدية مخيطة يدويًا بكميات صغيرة جدًا.",
            city = "أسيوط",
            phone = "+201077788990",
            whatsapp = "201077788990",
            email = "salam@khayt.eg",
            instagram = "khayt.eg",
            policyShipping = "شحن مصري 2-4 أيام، وشحن خليجي عبر شركة شحن معتمدة.",
            policyReturns = "لا يُقبل الإرجاع للإكسسوارات المخصّصة، غير ذلك 14 يومًا.",
            policyPrivacy = "بريدك يُستخدم للطلب فقط ويمكنك حذف حسابك في أي وقت.",
            rating = 4.8,
            productCount = 3,
            updatedAt = now,
        ),
    )

    private val products = listOf(
        // --- Noor Studio ---
        ProductEntity(
            id = "p_nour_1", brandId = "brand_nour", brandName = "نُور ستوديو",
            name = "قميص كتان واسع", nameEn = "Oversized Linen Shirt",
            description = "كتان مغسول 100%، قصّة واسعة، مثالي لصيف القاهرة.",
            priceEgp = 899.0, oldPriceEgp = 1099.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=600&q=80"), category = "tops", gender = "unisex",
            sizes = listOf("S", "M", "L", "XL"), colors = listOf("رملي", "زيتي"),
            stock = 24, rating = 4.8, reviewCount = 3,
            styleTags = listOf("casual", "minimal"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_nour_2", brandId = "brand_nour", brandName = "نُور ستوديو",
            name = "بنطلون واسع عالية الخصر", nameEn = "High-Waist Wide Trousers",
            description = "قصّة واسعة بخصر عالٍ وحزام قابل للفك.",
            priceEgp = 1250.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1594633312681-425c7b97ccd1?auto=format&fit=crop&w=600&q=80"), category = "bottoms", gender = "women",
            sizes = listOf("36", "38", "40", "42"), colors = listOf("أسود", "كريمي"),
            stock = 14, rating = 4.6, reviewCount = 2,
            styleTags = listOf("minimal", "classic"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_nour_3", brandId = "brand_nour", brandName = "نُور ستوديو",
            name = "جاكيت مشمع خفيف", nameEn = "Light Matte Jacket",
            description = "طبقة خارجية مقاومة للرذاذ بلون برقوقي هادئ.",
            priceEgp = 2450.0, oldPriceEgp = 2900.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=600&q=80"), category = "outerwear", gender = "unisex",
            sizes = listOf("M", "L"), colors = listOf("برقوقي"),
            stock = 6, rating = 4.5, reviewCount = 1,
            styleTags = listOf("edgy", "street"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_nour_4", brandId = "brand_nour", brandName = "نُور ستوديو",
            name = "فستان كتان متوسط الطول", nameEn = "Midi Linen Dress",
            description = "فستان بقصّة مستقيمة وجيبين جانبيين.",
            priceEgp = 1690.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=600&q=80"), category = "dresses", gender = "women",
            sizes = listOf("S", "M", "L"), colors = listOf("أبيض مكسور", "أخضر زيتي"),
            stock = 9, rating = 4.9, reviewCount = 4,
            styleTags = listOf("boho", "casual"), isApproved = true, updatedAt = now,
        ),
        // --- Sekka 9 ---
        ProductEntity(
            id = "p_sikka_1", brandId = "brand_sikka", brandName = "سكة ٩",
            name = "تيشيرت أوفرسايز مطبوع", nameEn = "Printed Oversized Tee",
            description = "قطن ثقيل 220 جرام بطباعة سلك سكرين محدودة.",
            priceEgp = 549.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=600&q=80"), category = "tops", gender = "unisex",
            sizes = listOf("S", "M", "L", "XL"), colors = listOf("أبيض", "أسود"),
            stock = 40, rating = 4.6, reviewCount = 5,
            styleTags = listOf("street", "casual"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_sikka_2", brandId = "brand_sikka", brandName = "سكة ٩",
            name = "هودي شتوي بغطاء رأس", nameEn = "Heavy Hoodie",
            description = "فليس داخلي دافئ وقصّة بوكسر مع جيب كنغر.",
            priceEgp = 1399.0, oldPriceEgp = 1599.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1556821840-3a63f95609a7?auto=format&fit=crop&w=600&q=80"), category = "tops", gender = "unisex",
            sizes = listOf("M", "L", "XL"), colors = listOf("رمادي ملكي", "أسود"),
            stock = 18, rating = 4.7, reviewCount = 3,
            styleTags = listOf("street", "sporty"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_sikka_3", brandId = "brand_sikka", brandName = "سكة ٩",
            name = "شورت قطن بجيوب", nameEn = "Cargo Cotton Shorts",
            description = "شورت بقصّة واسعة وجيوب جانبية عميقة.",
            priceEgp = 699.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1473966968600-fa801b869a1a?auto=format&fit=crop&w=600&q=80"), category = "bottoms", gender = "men",
            sizes = listOf("30", "32", "34", "36"), colors = listOf("كاكية", "أسود"),
            stock = 22, rating = 4.2, reviewCount = 2,
            styleTags = listOf("street", "sporty"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_sikka_4", brandId = "brand_sikka", brandName = "سكة ٩",
            name = "قبعة كاب مطرزة", nameEn = "Embroidered Cap",
            description = "كاب قطن بشعار مطرّز بخيوط ذهبية.",
            priceEgp = 349.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1588850561407-ed78c282e89b?auto=format&fit=crop&w=600&q=80"), category = "accessories", gender = "unisex",
            sizes = listOf("ONE"), colors = listOf("أسود", "بيج"),
            stock = 50, rating = 4.4, reviewCount = 1,
            styleTags = listOf("street"), isApproved = true, updatedAt = now,
        ),
        // --- Delta Knit ---
        ProductEntity(
            id = "p_delta_1", brandId = "brand_delta", brandName = "دلتا نيت",
            name = "كنزة تريكو بقطن مصري", nameEn = "Egyptian Cotton Sweater",
            description = "حياكة قطن مصري 100% بغرزة بسيطة وياقة دائرية.",
            priceEgp = 1150.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1576566588028-4147f3842f27?auto=format&fit=crop&w=600&q=80"), category = "tops", gender = "unisex",
            sizes = listOf("S", "M", "L"), colors = listOf("بيج", "كحلي"),
            stock = 16, rating = 4.5, reviewCount = 2,
            styleTags = listOf("classic", "minimal"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_delta_2", brandId = "brand_delta", brandName = "دلتا نيت",
            name = "كارديغان مفتوح", nameEn = "Open Cardigan",
            description = "كارديغان طويل بأزرار صدفية.",
            priceEgp = 1490.0, oldPriceEgp = 1750.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1539533018447-63fcce2678e3?auto=format&fit=crop&w=600&q=80"), category = "outerwear", gender = "women",
            sizes = listOf("S", "M", "L"), colors = listOf("كريمي", "بني"),
            stock = 7, rating = 4.6, reviewCount = 3,
            styleTags = listOf("classic", "boho"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_delta_3", brandId = "brand_delta", brandName = "دلتا نيت",
            name = "جوارب محبوكة (3 أزواج)", nameEn = "Knitted Socks Pack",
            description = "ثلاثة أزواج من الصوف المخلوط بألوان ترابية.",
            priceEgp = 299.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1520903920243-00d872a2d1c9?auto=format&fit=crop&w=600&q=80"), category = "accessories", gender = "unisex",
            sizes = listOf("39-42", "43-46"), colors = listOf("متعدد"),
            stock = 60, rating = 4.1, reviewCount = 1,
            styleTags = listOf("casual"), isApproved = true, updatedAt = now,
        ),
        // --- Khayt ---
        ProductEntity(
            id = "p_khayt_1", brandId = "brand_khayt", brandName = "خيط",
            name = "حقيبة كتف جلدية", nameEn = "Leather Crossbody",
            description = "جلد طبيعي مدبوغ نباتيًا بخياطة يدوية.",
            priceEgp = 2200.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1544816155-12df9643f363?auto=format&fit=crop&w=600&q=80"), category = "bags", gender = "women",
            sizes = listOf("ONE"), colors = listOf("بني طبيعي", "أسود"),
            stock = 5, rating = 4.9, reviewCount = 4,
            styleTags = listOf("classic", "minimal"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_khayt_2", brandId = "brand_khayt", brandName = "خيط",
            name = "محفظة جلدية صغيرة", nameEn = "Compact Leather Wallet",
            description = "محفظة بستة جيوب للبطاقات وجيب للعملات.",
            priceEgp = 750.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1586350977771-b3b0abd50c82?auto=format&fit=crop&w=600&q=80"), category = "accessories", gender = "unisex",
            sizes = listOf("ONE"), colors = listOf("عنابي", "أسود"),
            stock = 12, rating = 4.7, reviewCount = 2,
            styleTags = listOf("classic"), isApproved = true, updatedAt = now,
        ),
        ProductEntity(
            id = "p_khayt_3", brandId = "brand_khayt", brandName = "خيط",
            name = "حزام جلد مجدول", nameEn = "Braided Leather Belt",
            description = "حزام مجدول بمشبك معدني ذهبي.",
            priceEgp = 590.0, oldPriceEgp = 690.0,
            imageUrls = listOf("https://images.unsplash.com/photo-1624222247344-550fb60583dc?auto=format&fit=crop&w=600&q=80"), category = "accessories", gender = "unisex",
            sizes = listOf("85", "95", "105"), colors = listOf("بني"),
            stock = 0, rating = 4.4, reviewCount = 1,
            styleTags = listOf("classic", "edgy"), isApproved = true, updatedAt = now,
        ),
    )

    private val reviews = listOf(
        ReviewEntity("rev_1", "p_nour_1", "مريم", 5, "الخامة ممتازة والقصّة زي الصور بالظبط.", now),
        ReviewEntity("rev_2", "p_nour_1", "أحمد", 4, "شيك جدًا بس الكتّاع شوية ثقيل للصيف.", now),
        ReviewEntity("rev_3", "p_nour_1", "سلمى", 5, "أحسن قطعة اشتريتها السنة دي.", now),
        ReviewEntity("rev_4", "p_sikka_1", "يوسف", 5, "الطباعة قوية بعد الغسيل مرتين.", now),
        ReviewEntity("rev_5", "p_sikka_1", "نور", 4, "قياس كبير شوية، خد مقاس أصغر.", now),
        ReviewEntity("rev_6", "p_khayt_1", "هبة", 5, "الجلد أصلي والخياطة نضيفة.", now),
        ReviewEntity("rev_7", "p_delta_1", "كريم", 4, "دافي وخفيف.", now),
        ReviewEntity("rev_8", "p_nour_4", "دعاء", 5, "مريح وعملي للشغل.", now),
        ReviewEntity("rev_9", "p_sikka_2", "طارق", 5, "أفضل هودي في السعر ده.", now),
        ReviewEntity("rev_10", "p_khayt_2", "منى", 4, "صغيرة شوية بس جودتها عالية.", now),
    )

    override suspend fun fetchProducts(): List<ProductEntity> = products

    override suspend fun fetchBrands(): List<BrandEntity> = brands

    override suspend fun fetchReviews(): List<ReviewEntity> = reviews
}
