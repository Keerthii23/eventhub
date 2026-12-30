# Event update validation test cases

The update request validation suite exercises the complete event edit payload:
required title and venue, maximum title length, positive capacity, and a valid
time window. It verifies that a valid update passes and invalid input is
rejected by Jakarta Bean Validation before the controller invokes the service.
