package com.HimalayanAuto.CFMoto.model.common.enums;

/**
 * Public website pages that support editable content sections.
 *
 * A WebsiteSection row belongs to exactly one page. Multiple sections
 * per page are allowed and ordered by sortOrder (e.g. HOME may have
 * 'hero_intro', 'why_choose_us', 'showroom_gallery', 'testimonials').
 *
 * Managed from the admin CMS; rendered by the public Next.js site.
 */
public enum WebsitePage {

    /** Landing page: hero, featured models, promos, testimonials. */
    HOME,

    /** About the dealership: story, team, showroom photos. */
    ABOUT,

    /** Contact page: address block, map embed, opening hours. */
    CONTACT,

    /** Service page: workshop intro, service packages, booking CTA. */
    SERVICES
}
