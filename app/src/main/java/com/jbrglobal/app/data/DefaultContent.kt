package com.jbrglobal.app.data

/**
 * Starter content for the six mandatory policy pages. This is real, editable content
 * written into Firestore once by the admin ("Install 6 policy pages"), not mock product
 * data. Every word can be edited in Admin > Pages.
 */
object DefaultContent {

    private fun page(
        slug: String,
        title: String,
        subtitle: String,
        sections: List<PageSection>,
    ) = CustomPage(
        id = slug,
        slug = slug,
        title = title,
        subtitle = subtitle,
        sections = sections,
        published = true,
        isPolicy = true,
        showInFooter = true,
    )

    private fun text(title: String, body: String) = PageSection(SectionType.TEXT, title, body)
    private fun heading(title: String) = PageSection(SectionType.HEADING, title, "")
    private fun bullets(title: String, body: String) = PageSection(SectionType.BULLETS, title, body)

    val policies: List<CustomPage> = listOf(
        page(
            "about-us", "About Us", "Everything You Need. One Platform.",
            listOf(
                text(
                    "Who we are",
                    "JBR GLOBAL is a multi-category online marketplace built to bring everyday essentials and premium products together in one place. From grocery and food to fashion, electronics and home needs, we work with trusted sellers and suppliers so customers can shop with confidence."
                ),
                text(
                    "What we stand for",
                    "We believe shopping should be simple, transparent and reliable. Every product listing shows an honest price, clear product information and real availability. Our team verifies sellers, monitors stock accuracy and keeps the catalogue updated in real time."
                ),
                bullets(
                    "Why customers choose JBR GLOBAL",
                    "Carefully selected products across multiple categories\nTransparent pricing with visible discounts\nSecure checkout with UPI, cards, netbanking and cash on delivery\nOrder tracking from confirmation to delivery\nResponsive customer support for every order"
                ),
                text(
                    "Our commitment",
                    "We continuously improve our catalogue, delivery network and support so that every order reaches you on time and in the condition you expect. If something is not right, our return and cancellation policy is designed to resolve it quickly."
                ),
            )
        ),
        page(
            "contact-us", "Contact Us", "We are here to help with products, orders and support.",
            listOf(
                text(
                    "Talk to our team",
                    "For questions about a product, an existing order, delivery, payment or returns, contact the JBR GLOBAL support team. Please keep your order number ready so we can help you faster."
                ),
                bullets(
                    "How to reach us",
                    "Phone and WhatsApp support during business hours\nEmail support for order, payment and invoice queries\nOrder-specific help from My Orders > Order details\nSeller and partnership enquiries through the same channels"
                ),
                text(
                    "Response time",
                    "We aim to respond to every message within one business day. Delivery-related issues are escalated to our logistics partner the same day they are reported."
                ),
                text(
                    "Business details",
                    "JBR GLOBAL operates from West Bengal, India. The current phone number, email address and service location are always shown in the footer of the app and can be updated at any time from the admin panel."
                ),
            )
        ),
        page(
            "privacy-policy", "Privacy Policy", "How JBR GLOBAL collects, uses and protects your information.",
            listOf(
                text(
                    "Information we collect",
                    "When you create an account or place an order we collect your name, email address, mobile number and delivery address. Payment information is processed by our payment partner; we never store your card number, UPI PIN or banking password."
                ),
                text(
                    "How we use your information",
                    "Your details are used to create and deliver your orders, send order and delivery updates, provide customer support, prevent fraud and improve the shopping experience. We do not sell your personal data."
                ),
                bullets(
                    "Who we share data with",
                    "Delivery partners, limited to the details needed to deliver your order\nPayment gateway providers for processing and verifying payments\nGovernment or legal authorities where required by law\nService providers who help us run the app under strict confidentiality"
                ),
                text(
                    "Data storage and security",
                    "Account and order data is stored securely in our cloud database with access controls. Only authorised administrators can access management data, and customer accounts can never open admin functions."
                ),
                text(
                    "Your choices",
                    "You can update your profile and saved addresses at any time from My Account. To request deletion of your account data, contact our support team using the details in the footer."
                ),
            )
        ),
        page(
            "terms-and-conditions", "Terms & Conditions", "The rules that apply when you shop with JBR GLOBAL.",
            listOf(
                text(
                    "Acceptance of terms",
                    "By creating an account or placing an order on JBR GLOBAL you agree to these terms. If you do not agree, please do not use the platform."
                ),
                bullets(
                    "Using the platform",
                    "You must provide accurate account, contact and delivery details\nYou are responsible for activity under your account\nYou must not misuse the platform, place fraudulent orders or attempt to access admin functions\nProduct images are indicative; slight variation in packaging or appearance is possible"
                ),
                text(
                    "Pricing and availability",
                    "All prices are shown in Indian Rupees and include applicable taxes unless stated otherwise. Prices and stock can change without notice. If an item becomes unavailable after you order, we will contact you and refund any amount already paid."
                ),
                text(
                    "Orders and payment",
                    "An order is confirmed only after successful payment authorisation or acceptance of a cash-on-delivery order. We may cancel an order in case of pricing errors, suspected fraud or delivery unavailability, with a full refund where payment was taken."
                ),
                text(
                    "Limitation of liability",
                    "JBR GLOBAL is not liable for indirect losses arising from delayed delivery caused by events beyond our control, such as weather, strikes or transport disruptions. Our liability for any order is limited to the amount paid for that order."
                ),
            )
        ),
        page(
            "return-cancellation", "Return & Cancellation", "Clear rules for cancellations, returns and refunds.",
            listOf(
                heading("Cancellation"),
                bullets(
                    "When you can cancel",
                    "Before the order is packed: free cancellation from My Orders\nAfter packing but before dispatch: cancellation may be accepted with a small handling deduction\nAfter dispatch: cancellation is not possible; please refuse delivery or raise a return request\nCash-on-delivery orders that are repeatedly refused may lead to restricted COD access"
                ),
                heading("Returns"),
                bullets(
                    "Return eligibility",
                    "Damaged, defective or wrong items must be reported within 48 hours of delivery with photos\nGrocery, food and personal-care items can be returned only if damaged, expired or incorrect\nFashion items must be unused with original tags and packaging\nElectronics must include all accessories and the original box"
                ),
                heading("Refunds"),
                text(
                    "Refund timeline",
                    "Approved refunds are processed to the original payment method within 5-7 business days. Cash-on-delivery refunds are made by bank transfer or UPI after we receive your account details. Shipping charges are refunded only when the return is caused by an error on our side."
                ),
                text(
                    "How to start a return",
                    "To start a return or cancellation, open My Orders, select the order and contact support with your order number. Our team will confirm eligibility and arrange pickup where available."
                ),
            )
        ),
        page(
            "shipping-delivery", "Shipping & Delivery", "Where we deliver, how long it takes and what it costs.",
            listOf(
                text(
                    "Delivery coverage",
                    "JBR GLOBAL delivers across serviceable pin codes in India. The delivery estimate shown at checkout is calculated from your address and the availability of the items in your cart."
                ),
                bullets(
                    "Delivery timelines",
                    "Metro cities: usually 2-4 business days\nOther cities and towns: usually 3-6 business days\nRemote pin codes: 5-8 business days, subject to courier coverage\nLarge or bulky items may take longer; the estimate is shown before payment"
                ),
                text(
                    "Shipping charges",
                    "Shipping charges, if any, are displayed in the order summary before you pay. Free shipping promotions apply automatically when the cart value qualifies. Cash-on-delivery may carry an additional handling fee which is shown at checkout."
                ),
                text(
                    "Tracking your order",
                    "You will see live status updates in My Orders: placed, confirmed, packed, shipped, out for delivery and delivered. A tracking note from our team is added to the order whenever the shipment moves."
                ),
                text(
                    "Failed delivery",
                    "Our courier partner attempts delivery up to three times. If nobody is available, the order is returned to us and the amount is refunded after deduction of actual shipping costs, where applicable."
                ),
            )
        ),
    )

    val footer = FooterSettings(
        brand = "JBR GLOBAL",
        tagline = "Everything You Need. One Platform.",
        description = "Premium multi-category marketplace with simple shopping and convenient order tracking.",
        phone = "+91 9339030971",
        email = "hedaytulla20@gmail.com",
        location = "West Bengal, India",
        copyright = "\u00A9 2026 JBR GLOBAL. All rights reserved.",
    )
}
