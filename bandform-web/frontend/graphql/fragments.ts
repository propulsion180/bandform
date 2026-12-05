import { graphql } from "../gql";

export const BandCardFields = graphql(`
  fragment BandCardFields on Band {
    id
    name
    city
    region
    country
    genres {
      name
    }
    openPositions {
      id
      filled
    }
  }
`);

export const BandDetailFields = graphql(`
  fragment BandDetailFields on Band {
    id
    name
    description
    city
    region
    country
    owner {
      id
      name
    }
    genres {
      name
    }
    members {
      id
      role
      user {
        id
        name
      }
      instruments {
        name
      }
    }
    openPositions {
      id
      description
      filled
      instrument {
        id
        name
      }
      filledBy {
        id
        name
      }
    }
  }
`);

export const BandJoinRequestFields = graphql(`
  fragment BandJoinRequestFields on JoinRequest {
    id
    status
    message
    requestedDate
    invitedByBand
    autoMatched
    expiresAt
    proposedRole
    user {
      id
      name
    }
    position {
      id
      instrument {
        name
      }
    }
    interestedInstruments {
      name
    }
  }
`);

export const UserCardFields = graphql(`
  fragment UserCardFields on User {
    id
    name
    city
    region
    country
    instruments {
      name
    }
    genres {
      name
    }
  }
`);

export const MessageFields = graphql(`
  fragment MessageFields on Message {
    id
    body
    sentAt
    sender {
      id
      name
    }
  }
`);

export const MeFields = graphql(`
  fragment MeFields on User {
    id
    name
    email
    age
    city
    region
    country
    addressLine
    postcode
    description
    role
    status
    genres {
      name
    }
    instruments {
      name
    }
    bandMemberships {
      id
      role
      joinedDate
      band {
        id
        name
        owner {
          id
        }
      }
    }
  }
`);
